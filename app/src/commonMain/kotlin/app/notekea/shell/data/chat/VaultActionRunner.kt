package app.notekea.shell.data.chat

import app.notekea.core.appearance.domain.AppearanceStore
import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.appearance.domain.ThemeMode
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.NoteScanner
import app.notekea.core.notes.domain.files.RenameEntryUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.core.notes.domain.properties.NewNoteDefaults
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionRunner
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.DonePlan
import app.notekea.feature.chat.domain.actions.FoundNotes
import app.notekea.feature.chat.domain.actions.PlanPaths
import app.notekea.feature.chat.domain.writing.AppendedText
import app.notekea.feature.chat.domain.writing.TaskInserted
import app.notekea.feature.editor.domain.note.RenameAndUpdateLinksUseCase
import app.notekea.feature.tree.domain.bookmarks.BookmarkStore
import app.notekea.feature.tree.domain.files.ApplyTemplateUseCase
import app.notekea.feature.tree.domain.files.MoveEntryUseCase
import app.notekea.feature.tree.domain.files.OpenDailyNoteUseCase
import app.notekea.feature.tree.domain.files.Trash
import app.notekea.shell.domain.ChatVaultChanges
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class VaultActionRunner(
    private val noteContentStore: NoteContentStore,
    private val noteFileOperations: NoteFileOperations,
    noteScanner: NoteScanner,
    renameEntry: RenameEntryUseCase,
    updateLinksAfterRename: UpdateLinksAfterRenameUseCase,
    moveEntry: MoveEntryUseCase,
    private val applyLinkUpdates: ApplyLinkUpdatesUseCase,
    private val applyTemplate: ApplyTemplateUseCase,
    private val openDailyNote: OpenDailyNoteUseCase,
    bookmarkStore: BookmarkStore,
    private val trash: Trash,
    private val finder: VaultActionFinder,
    private val appearanceStore: AppearanceStore,
    private val newNoteDefaults: NewNoteDefaults,
    vaultChanges: ChatVaultChanges
) : ActionRunner {
    private val logger = Logger.withTag(LOG_TAG)
    private val lock = Mutex()

    private val reporter = ChatChangeReporter(bookmarkStore, vaultChanges)

    private val moves = EntryMoves(
        noteFileOperations,
        noteScanner,
        RenameAndUpdateLinksUseCase(
            noteScanner,
            renameEntry,
            updateLinksAfterRename
        ),
        updateLinksAfterRename,
        moveEntry,
        trash,
        reporter
    )

    private val staleValues = StaleValues(noteContentStore)
    private val journals = mutableMapOf<Long, ActionJournal>()
    private var nextId = 0L

    override suspend fun find(
        vaultPath: String,
        step: ActionStep,
        notes: Collection<NoteEntry>
    ): Outcome<FoundNotes, ActionProblem> = finder.find(
        vaultPath,
        step,
        notes
    )

    override suspend fun run(
        vaultPath: String,
        steps: List<ActionStep>,
        notes: Collection<NoteEntry>
    ): Outcome<DonePlan, ActionProblem> = lock.withLock {
        staleValues.problemOf(vaultPath, steps)?.let { return@withLock Outcome.Failure(it) }

        val journal = ActionJournal()

        val writer = NoteWriter(
            noteContentStore,
            noteFileOperations,
            applyLinkUpdates,
            applyTemplate,
            trash,
            finder,
            vaultPath,
            journal,
            newNoteDefaults,
            reporter
        )

        // All or nothing: failed or cancelled plans are undone. A step begun is always ended, so the journal is
        // complete.
        var files = notes.map { it.file.path }

        try {
            val ordered = TrashLast.ordered(RewritesFirst.ordered(steps))

            ordered.forEachIndexed { index, step ->
                currentCoroutineContext().ensureActive()

                val done = withContext(NonCancellable) {
                    runStep(
                        vaultPath,
                        step,
                        writer,
                        files,
                        ordered.take(index)
                    )
                }

                if (done is Outcome.Failure) return@withLock Outcome.Failure(left(journal, vaultPath, done.error))

                files = PlanPaths.filesAfter(listOf(step), files)
            }
        } catch (cancelled: CancellationException) {
            takenBack(journal, vaultPath)
            throw cancelled
        } catch (thrown: Throwable) {
            logger.e(thrown) { STEP_BROKE_MESSAGE }
            return@withLock Outcome.Failure(left(journal, vaultPath, ActionProblem.Broken))
        }

        val id = nextId++
        journals[id] = journal

        journals
            .keys
            .sorted()
            .dropLast(n = MAX_UNDOABLE)
            .forEach { journals.remove(it) }

        Outcome.Success(journal.plan(id))
    }

    override suspend fun setTheme(theme: String): Boolean {
        val mode = ThemeMode.named(theme)
        val colors = ColorTheme.named(theme)
        if (mode == null && colors == null) return false

        appearanceStore.update { it.copy(mode = mode ?: it.mode, theme = colors ?: it.theme) }

        return true
    }

    override suspend fun undo(vaultPath: String, done: DonePlan): Outcome<Unit, ActionProblem> = lock.withLock {
        // Journals live only while the app runs, so after a restart nothing can be undone.
        val journal = journals.remove(done.id)
            ?: return@withLock Outcome.Failure(ActionProblem.CannotUndo)

        val cannot = Outcome.Failure(ActionProblem.CannotUndo)
        if (takenBack(journal, vaultPath).isEmpty()) Outcome.Success(Unit) else cannot
    }

    private suspend fun left(journal: ActionJournal, vaultPath: String, problem: ActionProblem): ActionProblem {
        val stayed = takenBack(journal, vaultPath)
        if (stayed.isEmpty()) return problem

        logger.w { "$STAYED_MESSAGE: $problem" }
        return ActionProblem.PartStayed(stayed)
    }

    /**
     * What stayed as the plan left it. A failed step never stops the rest, and once begun it ends: half undone, nothing
     * could finish it.
     */
    private suspend fun takenBack(journal: ActionJournal, vaultPath: String): List<String> =
        withContext(NonCancellable) {
            val stayed = journal.undoSteps.asReversed().filterNot { step ->
                try {
                    step.takeBack(vaultPath)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (unexpected: Exception) {
                    logger.e(unexpected) { UNDO_BROKE_MESSAGE }
                    false
                }
            }

            (stayed.map { it.name } + journal.trashed.map { it.bare() }).distinct()
        }

    private suspend fun runStep(
        vaultPath: String,
        step: ActionStep,
        writer: NoteWriter,
        files: List<RelativePath>,
        earlier: List<ActionStep>
    ): Outcome<Unit, ActionProblem> = when (step.kind) {
        ActionKind.CREATE_NOTE -> {
            writer.createNote(step)
        }

        ActionKind.WRITE_FROM_NOTES,
        ActionKind.NOTES_FROM_TEXT,
        ActionKind.CLIP_URL -> {
            writer.createDrafts(step)
        }

        ActionKind.CREATE_CHART -> {
            if (step.notes.isEmpty()) {
                writer.createDrafts(step)
            } else {
                writer.redrawChart(step)
            }
        }

        ActionKind.MAKE_CARDS -> {
            writer.append(step.notes, step.text.orEmpty())
        }

        ActionKind.APPEND_TEXT -> {
            appended(vaultPath, step, writer, step.text.orEmpty())
        }

        ActionKind.ADD_TASK -> {
            appended(vaultPath, step, writer, taskLine(step), TaskInserted::of)
        }

        ActionKind.COMPLETE_TASK -> {
            writer.completeTask(step)
        }

        ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE -> {
            writer.changeLine(step)
        }

        ActionKind.REWRITE_NOTE -> {
            writer.rewriteNote(step)
        }

        ActionKind.SET_PROPERTY, ActionKind.ADD_TAG -> {
            writer.setProperty(step) { path, text -> staleValues.isStale(text, step, path, earlier) }
        }

        ActionKind.LINK_NOTES -> {
            linkNotes(step, writer, files)
        }

        ActionKind.BOOKMARK -> {
            reporter.bookmarked(vaultPath, step, writer.journal)
        }

        ActionKind.CREATE_FOLDER -> {
            writer.createFolder(step.folder ?: RelativePath.ROOT)
        }

        ActionKind.RENAME -> {
            moves.rename(vaultPath, step, writer.journal)
        }

        ActionKind.MOVE -> {
            moves.move(vaultPath, step, writer)
        }

        ActionKind.TRASH -> {
            moves.trashed(vaultPath, step, writer.journal)
        }

        ActionKind.SET_THEME -> {
            val before = appearanceStore.observe().first()
            val isKnown = setTheme(step.theme.orEmpty())

            writer.journal.undoable(step.theme.orEmpty()) { _ ->
                appearanceStore.update { it.copy(mode = before.mode, theme = before.theme) }
                true
            }

            val unknown = ActionProblem.Missing(step.kind, ActionField.THEME)
            if (isKnown) Outcome.Success(Unit) else Outcome.Failure(unknown)
        }

        else -> {
            writer.otherwise(step)
        }
    }

    private suspend fun appended(
        vaultPath: String,
        step: ActionStep,
        writer: NoteWriter,
        text: String,
        placed: (before: String, added: String) -> String = AppendedText::of
    ): Outcome<Unit, ActionProblem> = when (val notes = notesOrToday(vaultPath, step, writer)) {
        is Outcome.Success -> writer.append(notes.value, text, placed)
        is Outcome.Failure -> notes
    }

    private suspend fun notesOrToday(
        vaultPath: String,
        step: ActionStep,
        writer: NoteWriter
    ): Outcome<List<RelativePath>, ActionProblem> {
        if (step.notes.isNotEmpty()) return Outcome.Success(step.notes)

        val today = when (val opened = openDailyNote(vaultPath, newDay = step.newDay)) {
            is Outcome.Success -> opened.value
            is Outcome.Failure -> return Outcome.Failure(problemOf(opened.error))
        }

        // A daily note made by the step is trashed by Undo only while unchanged.
        if (today.isNew) {
            writer.recordMade(today.path, noteContentStore.read(vaultPath, today.path).orEmpty())
        }

        return Outcome.Success(listOf(today.path))
    }

    private fun problemOf(error: NotesError): ActionProblem = when (error) {
        is NotesError.DayUnclear -> ActionProblem.DayUnclear(error.day, error.notes)
        is NotesError.OperationFailed -> ActionProblem.NotWritten(error.path)
        is NotesError.PermissionDenied -> ActionProblem.NotWritten(error.path)
        else -> ActionProblem.UnknownNote("")
    }

    private fun taskLine(step: ActionStep): String {
        val due = step
            .due
            ?.let { CalendarDate.ISO_DAY.find(it)?.value }
            ?.let { CalendarDate.ofIso(it) }
            ?.let { " 📅 ${it.iso}" }
            .orEmpty()

        val text = step
            .text
            .orEmpty()
            .replace(regex = LINE_BREAKS, replacement = " ")
            .let(::taskTextOf)
            .trim()

        return MarkdownSyntax.BULLET + MarkdownSyntax.TASK_BOX + text + due
    }

    private fun taskTextOf(written: String): String {
        val unmarked = LineMarks
            .of(line = written.trim(), isBoxGapNeeded = false)
            .text
            .removePrefix(EMPTY_BOX)

        val boxed = LineMarks.of(MarkdownSyntax.BULLET + unmarked.trim(), false)

        return if (boxed.isCheckbox) boxed.text else unmarked
    }

    private suspend fun linkNotes(
        step: ActionStep,
        writer: NoteWriter,
        files: List<RelativePath>
    ): Outcome<Unit, ActionProblem> {
        val target = step.target ?: return Outcome.Success(Unit)
        if (step.notes.isEmpty()) return Outcome.Failure(ActionProblem.UnknownNote(""))

        if (target.isChart) return writer.append(step.notes, "![[${target.name}]]")

        val links = LinkResolver.of(files + target)
        val texts = step.notes.groupBy { links.linkTo(target, it) }

        texts.forEach { (text, notes) ->
            val written = writer.append(notes, text)
            if (written is Outcome.Failure) return written
        }

        return Outcome.Success(Unit)
    }

    private companion object {
        const val LOG_TAG = "VaultActionRunner"
        const val STEP_BROKE_MESSAGE = "A step of the chat's card broke"
        const val STAYED_MESSAGE = "A card's plan was not all taken back"
        const val UNDO_BROKE_MESSAGE = "A step of the chat's Undo broke"
        const val MAX_UNDOABLE = 20
        val LINE_BREAKS = Regex("\\s*\\r?\\n\\s*")
        const val EMPTY_BOX = "[]"
    }
}
