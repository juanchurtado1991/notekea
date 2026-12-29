package app.notekea.shell.data.chat

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionRunner
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.DonePlan
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.PlanPaths
import app.notekea.chat.domain.writing.AppendedText
import app.notekea.chat.domain.writing.TaskInserted
import app.notekea.core.appearance.domain.AppearanceStore
import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.appearance.domain.ThemeMode
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NewNoteDefaults
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NoteScanner
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.editor.domain.RenameAndUpdateLinksUseCase
import app.notekea.shell.domain.ChatVaultChanges
import app.notekea.tree.domain.ApplyTemplateUseCase
import app.notekea.tree.domain.BookmarkStore
import app.notekea.tree.domain.MoveEntryUseCase
import app.notekea.tree.domain.OpenDailyNoteUseCase
import app.notekea.tree.domain.Trash
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The chat's [ActionRunner]: writes go through [NoteRewrite]s, which leave a note edited meanwhile alone; renames and
 * moves update links as the tree does. Every plan keeps a journal so Undo takes it back; the system's trash keeps what
 * went there.
 */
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

        // A plan is done whole or not at all: what it did before the step that failed, threw or was cancelled is
        // taken back. A step begun is always ended, so the journal holds all it did: a plan is cancelled between two.
        // The trash cannot give back what it took, so it goes last, after every other step succeeded (A11).
        var files = notes.map { it.file.path }

        try {
            TrashLast.ordered(RewritesFirst.ordered(steps)).forEach { step ->
                currentCoroutineContext().ensureActive()

                val done = withContext(NonCancellable) {
                    runStep(
                        vaultPath,
                        step,
                        writer,
                        files
                    )
                }

                if (done is Outcome.Failure) {
                    takenBack(journal, vaultPath)
                    return@withLock done
                }

                files = PlanPaths.filesAfter(listOf(step), files)
            }
        } catch (thrown: Throwable) {
            takenBack(journal, vaultPath)
            throw thrown
        }

        val id = nextId++
        journals[id] = journal

        // Only the latest plans can be undone: a journal holds what the notes were, so all of them would grow with
        // the session.
        journals
            .keys
            .sorted()
            .dropLast(n = MAX_UNDOABLE)
            .forEach { journals.remove(it) }

        Outcome.Success(journal.plan(id))
    }

    // The theme and the mode the words name, each by its own name ("dark forest" is both); naming neither is false.
    override suspend fun setTheme(theme: String): Boolean {
        val mode = ThemeMode.named(theme)
        val colors = ColorTheme.named(theme)
        if (mode == null && colors == null) return false

        appearanceStore.update { it.copy(mode = mode ?: it.mode, theme = colors ?: it.theme) }

        return true
    }

    override suspend fun undo(
        vaultPath: String,
        done: DonePlan
    ): Outcome<Unit, ActionProblem> = lock.withLock {
        // The steps are kept while the app runs: after it was closed there is nothing to take back with, and
        // saying "undone" would be untrue.
        val journal = journals.remove(done.id)
            ?: return@withLock Outcome.Failure(ActionProblem.CannotUndo)

        val cannot = Outcome.Failure(ActionProblem.CannotUndo)
        if (takenBack(journal, vaultPath)) Outcome.Success(Unit) else cannot
    }

    // Each step of the journal undone, newest first, one that fails never stopping the rest; whether all of the plan
    // was, which what went to the trash never is. Once begun it ends: half taken back, nothing could undo the rest.
    private suspend fun takenBack(
        journal: ActionJournal,
        vaultPath: String
    ): Boolean = withContext(NonCancellable) {
        val undone = journal.undoSteps.asReversed().map { step ->
            try {
                step(vaultPath)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (unexpected: Exception) {
                logger.e(unexpected) { UNDO_BROKE_MESSAGE }
                false
            }
        }

        undone.all { it } && journal.trashed.isEmpty()
    }

    private suspend fun runStep(
        vaultPath: String,
        step: ActionStep,
        writer: NoteWriter,
        files: List<RelativePath>
    ): Outcome<Unit, ActionProblem> = when (step.kind) {
        ActionKind.CREATE_NOTE -> {
            writer.createNote(step)
        }

        ActionKind.WRITE_FROM_NOTES,
        ActionKind.NOTES_FROM_TEXT,
        ActionKind.CLIP_URL -> {
            writer.createDrafts(step)
        }

        // A chart drawn again in its place is written over ([ChartPlace]); a new one is created.
        ActionKind.CREATE_CHART -> {
            if (step.notes.isEmpty()) {
                writer.createDrafts(step)
            } else {
                writer.redrawChart(step)
            }
        }

        ActionKind.MAKE_CARDS -> {
            writer.append(
                step.notes,
                step.text.orEmpty()
            )
        }

        ActionKind.APPEND_TEXT -> {
            appended(vaultPath, step, writer, step.text.orEmpty())
        }

        ActionKind.ADD_TASK -> {
            // After the note's last task, where its list is: at the end, it would go under the last section.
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
            writer.setProperty(step)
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

            writer.journal.undoSteps += { _ ->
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

    /** The step's notes, or today's daily note (made if missing) when it names none. */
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

        // A daily note the step had to make goes with Undo too, only while it holds what it was made with: the
        // person may have written in it since (A3).
        if (today.isNew) {
            writer.recordMade(
                today.path,
                noteContentStore.read(vaultPath, today.path).orEmpty()
            )
        }

        return Outcome.Success(listOf(today.path))
    }

    // Why today's note could not be had.
    private fun problemOf(error: NotesError): ActionProblem = when (error) {
        is NotesError.DayUnclear -> ActionProblem.DayUnclear(error.day, error.notes)
        is NotesError.OperationFailed -> ActionProblem.NotWritten(error.path)
        is NotesError.PermissionDenied -> ActionProblem.NotWritten(error.path)
        else -> ActionProblem.UnknownNote("")
    }

    // One task line whatever the model wrote: its own marker ("[ ] x", "- [x] x") left out, its lines joined, and
    // the due day only when it is a real one (T13).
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

    // A task's words past the marks the model may write before them: a list's marker and a box, the box also alone
    // or with no space after it ("[ ] Buy milk", "[]Buy", "- [ ]Buy milk"), and a heading's, a quote's or a table's
    // marks, which no task's text opens with ("# Buy milk" is "Buy milk").
    private fun taskTextOf(written: String): String {
        val unmarked = LineMarks
            .of(
                line = written.trim(),
                isBoxGapNeeded = false
            ).text
            .removePrefix(EMPTY_BOX)

        val boxed = LineMarks.of(
            MarkdownSyntax.BULLET + unmarked.trim(),
            false
        )

        return if (boxed.isCheckbox) boxed.text else unmarked
    }

    // The link as the vault resolves it: a bare name two notes share led to either of them (A10).
    private suspend fun linkNotes(
        step: ActionStep,
        writer: NoteWriter,
        files: List<RelativePath>
    ): Outcome<Unit, ActionProblem> {
        val target = step.target ?: return Outcome.Success(Unit)
        if (step.notes.isEmpty()) return Outcome.Failure(ActionProblem.UnknownNote(""))

        // A chart is put in the note as it is drawn, by its file's name: "[[name]]" would lead to a note of that name.
        if (target.isChart) return writer.append(step.notes, "![[${target.name}]]")

        // Apart for each note, as the same name may lead to another one from its folder.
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
        const val UNDO_BROKE_MESSAGE = "A step of the chat's Undo broke"
        const val MAX_UNDOABLE = 20
        val LINE_BREAKS = Regex("\\s*\\r?\\n\\s*")
        const val EMPTY_BOX = "[]"
    }
}
