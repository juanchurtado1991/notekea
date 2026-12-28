package app.notekea.shell.data.chat

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.NoteFileName
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.writing.AppendedText
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.memory.domain.MemoryEdit
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NewNoteDefaults
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.createMissingFolders
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.links.RewriteProblem
import app.notekea.tree.domain.ApplyTemplateUseCase
import app.notekea.tree.domain.Trash

/** Writes notes for one plan, each change kept in [journal] to be taken back. */
internal class NoteWriter(
    private val noteContentStore: NoteContentStore,
    private val noteFileOperations: NoteFileOperations,
    private val applyLinkUpdates: ApplyLinkUpdatesUseCase,
    private val applyTemplate: ApplyTemplateUseCase,
    private val trash: Trash,
    private val finder: VaultActionFinder,
    private val vaultPath: String,
    val journal: ActionJournal,
    private val defaults: NewNoteDefaults,
    private val reporter: ChatChangeReporter
) {
    suspend fun createNote(step: ActionStep): Outcome<Unit, ActionProblem> {
        val draft = step.content.firstOrNull()

        val titled = "# ${step.title}\n"

        // Made empty for a template, which brings its own title: "# Meeting with Ana" came twice (the user suite).
        val text = if (step.template != null) "" else draft?.text ?: titled

        val made = defaults.on(text)

        val path = when (val created = create(draft?.path ?: NoteFileName.pathIn(step.title, step.folder), made)) {
            is Outcome.Success -> created.value
            is Outcome.Failure -> return created
        }

        val template = step.template ?: return Outcome.Success(Unit)

        val applied = applyTemplate(
            vaultPath,
            path,
            template,
            step.due?.let { CalendarDate.ofIso(it) }
        )

        // A template not read or not written leaves the note as it was made, which is not the one the card showed: the
        // plan fails, and the note goes with it. One the person wrote in meanwhile is theirs: it stays as it is.
        val isUnfilled = applied is Outcome.Failure && noteContentStore.read(vaultPath, path) == made
        if (isUnfilled && text.isNotEmpty()) return Outcome.Failure(ActionProblem.UnknownNote(template.nameWithoutExtension))

        // Undo compares with the text the template made, or a note made from one stayed after Undo (A11).
        if (applied is Outcome.Success) {
            noteContentStore
                .read(vaultPath, path)
                ?.let { journal.madeTexts[path] = it }
        }

        return Outcome.Success(Unit)
    }

    suspend fun createDrafts(step: ActionStep): Outcome<Unit, ActionProblem> {
        step.content.forEach { draft ->
            // A note the chat writes starts with the properties every new note has, as one made by hand; a chart
            // is no note.
            val isNote = draft.path.isMarkdown
            val text = if (isNote) defaults.on(draft.text) else draft.text
            val created = create(draft.path, text)
            if (created is Outcome.Failure) return created
        }

        return Outcome.Success(Unit)
    }

    suspend fun createFolder(folder: RelativePath): Outcome<Unit, ActionProblem> {
        // A folder named "../.." would be made outside the vault.
        val unmade = ActionProblem.UnknownFolder(folder.value)
        if (!folder.isInside) return Outcome.Failure(unmade)

        // The folders above it too, from the top: a new folder typed "Frogs/Tadpoles" is made with Frogs.
        // A folder not made fails the step, which said done with no folder (code review 2026-12-11).
        val failed = createMissingFolders(noteFileOperations, vaultPath, folder) { made ->
            journal.undoSteps += { vault -> noteFileOperations.deleteEmptyFolder(vault, made) }
        }

        val isMade = failed == null && noteFileOperations.exists(vaultPath, folder)
        return if (isMade) Outcome.Success(Unit) else Outcome.Failure(unmade)
    }

    /** Where the note is, its folders named as the vault has them. */
    private suspend fun create(asked: RelativePath, text: String): Outcome<RelativePath, ActionProblem> {
        if (!asked.isInside) return Outcome.Failure(ActionProblem.UnknownFolder(asked.value))
        val path = noteFileOperations.placeOf(vaultPath, asked)

        path
            .parent
            ?.takeUnless { it.isRoot }
            ?.let { createFolder(it) }

        val isTaken = noteFileOperations.exists(vaultPath, path)

        if (isTaken) return Outcome.Failure(ActionProblem.Exists(path))

        val written = noteContentStore.write(vaultPath, path, text)

        val unwritable = ActionProblem.UnknownFolder(path.value)
        if (written is Outcome.Failure) return Outcome.Failure(unwritable)

        recordMade(path, text)

        return Outcome.Success(path)
    }

    /**
     * Keeps [path], just made with [text], for Undo, which trashes it only while it holds what it was made with: a note
     * the person changed since is theirs, and stays, not undone.
     */
    fun recordMade(path: RelativePath, text: String) {
        journal.created += path
        journal.madeTexts[path] = text

        journal.undoSteps += { vault ->
            when (noteContentStore.read(vault, path)) {
                null -> !noteFileOperations.exists(vault, path)
                journal.madeTexts[path] -> trash.moveToTrash(vault, path) is Outcome.Success
                else -> false
            }
        }
    }

    /** Adds [text] to each of [notes] where [placed] puts it: as a paragraph at the end, unless told otherwise. */
    suspend fun append(
        notes: List<RelativePath>,
        text: String,
        placed: (before: String, added: String) -> String = AppendedText::of
    ): Outcome<Unit, ActionProblem> {
        if (notes.isEmpty()) return Outcome.Failure(ActionProblem.UnknownNote(""))

        notes.forEach { path ->
            val before = noteContentStore.read(
                vaultPath,
                path
            ) ?: return Outcome.Failure(ActionProblem.UnknownNote(path.nameWithoutExtension))

            val after = placed(before, text)

            val written = rewritten(
                NoteRewrite(path, before, after)
            )

            if (written is Outcome.Failure) return written
        }

        return Outcome.Success(Unit)
    }

    /** A step of no kind above: a memory step writes the chat's memory; anything else is shown, not written. */
    suspend fun otherwise(step: ActionStep): Outcome<Unit, ActionProblem> = if (step.kind.isMemory) {
        remembered(step)
    } else {
        Outcome.Success(Unit)
    }

    /** A line put into or taken out of the chat's memory; the note is made when missing. */
    suspend fun remembered(step: ActionStep): Outcome<Unit, ActionProblem> {
        val path = VaultGuide.MEMORY
        val line = step.text.orEmpty()

        val before = noteContentStore.read(vaultPath, path)

        val isForgotten = step.kind == ActionKind.FORGET
        if (isForgotten && before == null) return Outcome.Success(Unit)

        val after = if (isForgotten) {
            MemoryEdit.forgotten(
                before.orEmpty(),
                line
            )
        } else {
            MemoryEdit.remembered(
                before.orEmpty(),
                line,
                MemorySection.of(step.property.orEmpty()),
                step.value.orEmpty()
            )
        }

        if (before == null) {
            return create(path, after).map { }
        }

        if (after == before) return Outcome.Success(Unit)

        return rewritten(
            NoteRewrite(path, before, after)
        )
    }

    // The note's tasks as they are now, not as the plan's index saw them: a task added before is found (T15).
    suspend fun completeTask(step: ActionStep): Outcome<Unit, ActionProblem> {
        val path = step.notes.firstOrNull()

        val text = path?.let {
            noteContentStore.read(vaultPath, it)
        } ?: return Outcome.Failure(ActionProblem.UnknownTask(step.text.orEmpty()))

        val done = finder.completeTask(
            vaultPath,
            step,
            CurrentTasks.writtenAs(step, text)
        )

        return when (done) {
            is Outcome.Success -> {
                record(done.value)
                Outcome.Success(Unit)
            }

            is Outcome.Failure -> {
                Outcome.Failure(done.error)
            }
        }
    }

    // The card's own line in the note as it is now: one gone or reworded since, or there twice, fails the plan, and no
    // other is changed in its place (4.2). Undo writes the line back.
    suspend fun changeLine(step: ActionStep): Outcome<Unit, ActionProblem> {
        val unknown = Outcome.Failure(ActionProblem.UnknownLine(step.line.orEmpty()))
        val path = step.notes.firstOrNull() ?: return unknown

        val before = noteContentStore.read(vaultPath, path) ?: return unknown

        val old = step.line.orEmpty()

        val after = if (step.kind == ActionKind.REMOVE_LINE) {
            LineEdit.removed(before, old, step.section)
        } else {
            LineEdit.changed(
                before,
                old,
                step.text.orEmpty(),
                step.section
            )
        } ?: return unknown

        return rewritten(
            NoteRewrite(path, before, after)
        )
    }

    /**
     * A note's text written again as the card shows it (`rewrite_note`), its properties as they are on disk now; Undo
     * writes it back as it was.
     */
    suspend fun rewriteNote(step: ActionStep): Outcome<Unit, ActionProblem> {
        val path = step.notes.firstOrNull()
        val name = path?.nameWithoutExtension.orEmpty()
        val unknown = Outcome.Failure(ActionProblem.UnknownNote(name))
        val body = step.content.firstOrNull()?.text
        if (path == null || body == null) return unknown
        val before = noteContentStore.read(vaultPath, path) ?: return unknown
        val document = NoteDocument.fromText(before)

        // Edited since the card was made, the note would lose what was written meanwhile: nothing is written.
        val isChanged = step.line != null && document.body != step.line
        if (isChanged) return Outcome.Failure(ActionProblem.NoteChanged(name))

        val after = document.copy(body = body).toText()

        return rewritten(
            NoteRewrite(path, before, after)
        )
    }

    /** A chart drawn again, written over its file as the card showed it: never over a change made since. */
    suspend fun redrawChart(step: ActionStep): Outcome<Unit, ActionProblem> {
        val draft = step.content.firstOrNull()
        val before = step.line
        val name = draft
            ?.path
            ?.let(ChartFile::nameOf)
            .orEmpty()
        val unknown = Outcome.Failure(ActionProblem.UnknownNote(name))
        if (draft == null || before == null) return unknown
        val redrawn = NoteRewrite(draft.path, before, draft.text)
        return rewritten(redrawn, name)
    }

    // A note that cannot be read fails the plan: a tag on a note moved away was written nowhere, and said done (A6).
    // A property not written fails it as every other write does: the note changed meanwhile, or the disk refused
    // (code review 2026-12-11); a tag the note already had writes nothing.
    suspend fun setProperty(step: ActionStep): Outcome<Unit, ActionProblem> {
        step.notes.forEach { path ->
            val name = path.nameWithoutExtension

            noteContentStore.read(
                vaultPath,
                path
            ) ?: return Outcome.Failure(ActionProblem.UnknownNote(name))

            val written = finder.setProperty(vaultPath, step, path)

            val done = recorded(written, name)
            if (done is Outcome.Failure) return done
        }

        return Outcome.Success(Unit)
    }

    /**
     * [rewrite] written only while the note is as it was read, and kept for Undo: a note changed meanwhile is left
     * alone and fails the plan, as does one the disk refused; never reported done.
     */
    private suspend fun rewritten(
        rewrite: NoteRewrite,
        name: String = rewrite.path.nameWithoutExtension
    ): Outcome<Unit, ActionProblem> = recorded(
        applyLinkUpdates.writeIfUnchanged(vaultPath, rewrite),
        name
    )

    /** A write's result as the plan's: what was written kept for Undo, or why the note [name] was not. */
    private suspend fun recorded(
        written: Outcome<NoteRewrite?, RewriteProblem>,
        name: String
    ): Outcome<Unit, ActionProblem> = when (written) {
        is Outcome.Success -> {
            written.value?.let { record(it) }
            Outcome.Success(Unit)
        }

        is Outcome.Failure -> {
            val problem = when (written.error) {
                RewriteProblem.Changed -> ActionProblem.NoteChanged(name)
                RewriteProblem.NotWritten -> ActionProblem.NotWritten(name)
                RewriteProblem.Unreadable -> ActionProblem.TagsUnreadable(name)
            }

            Outcome.Failure(problem)
        }
    }

    /**
     * Keeps a change already written, so Undo writes it back unless the note changed again; one not written back is a
     * failed Undo step, never counted as done. The window is told both times.
     */
    private suspend fun record(rewrite: NoteRewrite) {
        journal.changed += rewrite.path

        journal.undoSteps += { vault ->
            val undone = applyLinkUpdates.ifUnchanged(vault, rewrite.reversed())
            if (undone != null) reporter.rewritten(vault, rewrite.path)
            undone != null
        }

        reporter.rewritten(vaultPath, rewrite.path)
    }
}
