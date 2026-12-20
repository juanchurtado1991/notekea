package app.notekea.shell.data.chat

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionRunner
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.DonePlan
import app.notekea.chat.domain.actions.FoundNotes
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
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.editor.domain.RenameAndUpdateLinksUseCase
import app.notekea.tree.domain.ApplyTemplateUseCase
import app.notekea.tree.domain.BookmarkStore
import app.notekea.tree.domain.MoveEntryUseCase
import app.notekea.tree.domain.OpenDailyNoteUseCase
import app.notekea.tree.domain.Trash
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The chat's [ActionRunner], composed from the features' use cases (3.9): writes go through [NoteRewrite]s, which
 * leave a note edited meanwhile alone; renames and moves update the links to what moved, as the tree does. Every plan
 * keeps a journal of what it did, so Undo takes it back; what went to the system's trash stays there.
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
    private val bookmarkStore: BookmarkStore,
    private val trash: Trash,
    private val finder: VaultActionFinder,
    private val appearanceStore: AppearanceStore,
    private val newNoteDefaults: NewNoteDefaults? = null
) : ActionRunner {
    private val lock = Mutex()

    private val moves = EntryMoves(
        noteFileOperations = noteFileOperations,
        noteScanner = noteScanner,
        renameAndUpdateLinks = RenameAndUpdateLinksUseCase(
            noteScanner = noteScanner,
            renameEntry = renameEntry,
            updateLinksAfterRename = updateLinksAfterRename
        ),
        updateLinksAfterRename = updateLinksAfterRename,
        moveEntry = moveEntry,
        trash = trash
    )

    private val journals = mutableMapOf<Long, ActionJournal>()
    private var nextId = 0L

    override suspend fun find(
        vaultPath: String,
        step: ActionStep,
        notes: Collection<NoteEntry>
    ): Outcome<FoundNotes, ActionProblem> = finder.find(
        vaultPath = vaultPath,
        step = step,
        notes = notes
    )

    override suspend fun run(
        vaultPath: String,
        steps: List<ActionStep>,
        notes: Collection<NoteEntry>
    ): Outcome<DonePlan, ActionProblem> = lock.withLock {
        val journal = ActionJournal()

        val writer = NoteWriter(
            noteContentStore = noteContentStore,
            noteFileOperations = noteFileOperations,
            applyLinkUpdates = applyLinkUpdates,
            applyTemplate = applyTemplate,
            trash = trash,
            finder = finder,
            vaultPath = vaultPath,
            journal = journal,
            notes = notes,
            defaults = newNoteDefaults
        )

        // A plan is done whole or not at all: what it did before the step that failed, threw or was cancelled is
        // taken back. The trash cannot give back what it took, so it goes last, after every other step succeeded
        // (A11).
        val links = LinkResolver(notePaths = notes.map { it.file.path })

        try {
            TrashLast.ordered(steps = steps).forEach { step ->
                val done = runStep(
                    vaultPath = vaultPath,
                    step = step,
                    writer = writer,
                    links = links
                )

                if (done is Outcome.Failure) {
                    takenBack(journal = journal, vaultPath = vaultPath)
                    return@withLock done
                }
            }
        } catch (thrown: Throwable) {
            withContext(context = NonCancellable) { takenBack(journal, vaultPath) }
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
            .forEach { journals.remove(key = it) }

        Outcome.Success(value = journal.plan(id = id))
    }

    // The theme and the mode the words name, each by its own name ("dark forest" is both); naming neither is false.
    override suspend fun setTheme(theme: String): Boolean {
        val mode = ThemeMode.named(words = theme)
        val colors = ColorTheme.named(words = theme)
        if (mode == null && colors == null) return false

        val appearance = appearanceStore.observe().first()

        appearanceStore.save(
            appearance = appearance.copy(
                mode = mode ?: appearance.mode,
                theme = colors ?: appearance.theme
            )
        )

        return true
    }

    override suspend fun undo(
        vaultPath: String,
        done: DonePlan
    ): Outcome<Unit, ActionProblem> = lock.withLock {
        // The steps are kept while the app runs: after it was closed there is nothing to take back with, and
        // saying "undone" would be untrue.
        val journal = journals.remove(done.id)
            ?: return@withLock Outcome.Failure(error = ActionProblem.CannotUndo)

        val failed = takenBack(journal = journal, vaultPath = vaultPath)

        val cannot = Outcome.Failure(error = ActionProblem.CannotUndo)
        if (failed == 0) Outcome.Success(value = Unit) else cannot
    }

    // Each step of the journal undone, newest first, one that fails never stopping the rest; how many failed.
    private suspend fun takenBack(journal: ActionJournal, vaultPath: String): Int {
        var failed = 0

        journal.undoSteps.asReversed().forEach { step ->
            try {
                step(vaultPath)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed++
            }
        }

        return failed
    }

    private suspend fun runStep(
        vaultPath: String,
        step: ActionStep,
        writer: NoteWriter,
        links: LinkResolver
    ): Outcome<Unit, ActionProblem> = when (step.kind) {
        ActionKind.CREATE_NOTE -> {
            writer.createNote(step = step)
        }

        ActionKind.WRITE_FROM_NOTES,
        ActionKind.NOTES_FROM_TEXT,
        ActionKind.CLIP_URL -> {
            writer.createDrafts(step = step)
        }

        // A chart drawn again in its place is written over ([ChartPlace]); a new one is created.
        ActionKind.CREATE_CHART -> {
            if (step.notes.isEmpty()) {
                writer.createDrafts(step = step)
            } else {
                writer.redrawChart(step = step)
            }
        }

        ActionKind.MAKE_CARDS -> {
            writer.append(
                notes = step.notes,
                text = step.text.orEmpty()
            )
        }

        ActionKind.APPEND_TEXT -> {
            writer.append(
                notes = notesOrToday(vaultPath, step, writer.journal),
                text = step.text.orEmpty()
            )
        }

        ActionKind.ADD_TASK -> {
            // After the note's last task, where its list is: at the end, it would go under the last section.
            writer.append(
                notes = notesOrToday(vaultPath, step, writer.journal),
                text = taskLine(step = step),
                placed = TaskInserted::of
            )
        }

        ActionKind.COMPLETE_TASK -> {
            writer.completeTask(step = step)
        }

        ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE -> {
            writer.changeLine(step = step)
        }

        ActionKind.REWRITE_NOTE -> {
            writer.rewriteNote(step = step)
        }

        ActionKind.SET_PROPERTY, ActionKind.ADD_TAG -> {
            writer.setProperty(step = step)
        }

        ActionKind.LINK_NOTES -> {
            linkNotes(step = step, writer = writer, links = links)
        }

        ActionKind.BOOKMARK -> {
            bookmark(vaultPath = vaultPath, step = step, journal = writer.journal)
        }

        ActionKind.CREATE_FOLDER -> {
            writer.createFolder(folder = step.folder ?: RelativePath.ROOT)
        }

        ActionKind.RENAME -> {
            moves.rename(vaultPath = vaultPath, step = step, journal = writer.journal)
        }

        ActionKind.MOVE -> {
            moves.move(vaultPath = vaultPath, step = step, journal = writer.journal)
        }

        ActionKind.TRASH -> {
            moves.trashed(vaultPath = vaultPath, step = step, journal = writer.journal)
        }

        ActionKind.SET_THEME -> {
            val isKnown = setTheme(theme = step.theme.orEmpty())
            val unknown = ActionProblem.Missing(kind = step.kind, field = ActionField.THEME)
            if (isKnown) Outcome.Success(value = Unit) else Outcome.Failure(error = unknown)
        }

        else -> {
            writer.otherwise(step = step)
        }
    }

    /** The step's notes, or today's daily note (made if it is not there yet) when it names none. */
    private suspend fun notesOrToday(
        vaultPath: String,
        step: ActionStep,
        journal: ActionJournal
    ): List<RelativePath> {
        if (step.notes.isNotEmpty()) return step.notes

        val today = openDailyNote(vaultPath = vaultPath).valueOrNull() ?: return emptyList()

        // A daily note the step had to make goes with Undo too, only while it holds what it was made with: the
        // person may have written in it since (A3).
        if (today.isNew) {
            val made = noteContentStore.read(vaultPath = vaultPath, path = today.path).orEmpty()

            journal.created += today.path

            journal.undoSteps += { vault ->
                val now = noteContentStore.read(vaultPath = vault, path = today.path).orEmpty()

                if (now == made) {
                    val trashed = trash.moveToTrash(vaultPath = vault, path = today.path)
                    if (trashed is Outcome.Failure) throw UndoFailed()
                }
            }
        }

        return listOf(today.path)
    }

    // One task line whatever the model wrote: its own marker ("[ ] x", "- [x] x") left out, its lines joined, and
    // the due day only when it is a real one (T13).
    private fun taskLine(step: ActionStep): String {
        val due = step
            .due
            ?.let { DATE.find(input = it)?.destructured }
            ?.let { (year, month, day) ->
                CalendarDate(
                    year = year.toInt(),
                    month = month.toInt(),
                    day = day.toInt()
                )
                    .takeIf { it.isValid }
                    ?.let { " 📅 $year-$month-$day" }
            }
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
            )
            .text
            .removePrefix(prefix = EMPTY_BOX)

        val boxed = LineMarks.of(
            line = MarkdownSyntax.BULLET + unmarked.trim(),
            isBoxGapNeeded = false
        )

        return if (boxed.isCheckbox) boxed.text else unmarked
    }

    // The link as the vault resolves it: a bare name two notes share led to either of them (A10).
    private suspend fun linkNotes(
        step: ActionStep,
        writer: NoteWriter,
        links: LinkResolver
    ): Outcome<Unit, ActionProblem> {
        val target = step.target ?: return Outcome.Success(value = Unit)

        // A chart is put in the note as it is drawn, by its file's name: "[[name]]" would lead to a note of that name.
        val text = if (target.isChart) {
            "![[${target.name}]]"
        } else {
            "[[${links.wikiTarget(path = target)}]]"
        }

        return writer.append(notes = step.notes, text = text)
    }

    private suspend fun bookmark(
        vaultPath: String,
        step: ActionStep,
        journal: ActionJournal
    ): Outcome<Unit, ActionProblem> {
        val before = bookmarkStore.read(vaultPath = vaultPath)

        val wanted = (step.notes + listOfNotNull(step.folder)).filterNot {
            it in before
        }

        bookmarkStore.write(
            vaultPath = vaultPath,
            bookmarks = wanted.fold(before) { marks, path -> marks.toggled(path) }
        )

        journal.undoSteps += { path ->
            val now = bookmarkStore.read(vaultPath = path)

            val added = wanted.filter {
                it in now
            }

            bookmarkStore.write(
                vaultPath = path,
                bookmarks = added.fold(now) { marks, mark -> marks.toggled(mark) }
            )
        }

        return Outcome.Success(value = Unit)
    }

    private companion object {
        const val MAX_UNDOABLE = 20
        val DATE = Regex(pattern = "(\\d{4})-(\\d{2})-(\\d{2})")
        val LINE_BREAKS = Regex(pattern = "\\s*\\r?\\n\\s*")
        const val EMPTY_BOX = "[]"
    }
}
