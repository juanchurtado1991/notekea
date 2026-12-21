package app.notekea.shell.data.chat

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.NoteFileName
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.memory.domain.MemoryEdit
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NewNoteDefaults
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.RelativePath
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
    private val notes: Collection<NoteEntry>,
    private val defaults: NewNoteDefaults? = null
) {
    suspend fun createNote(step: ActionStep): Outcome<Unit, ActionProblem> {
        val draft = step.content.firstOrNull()

        val path = draft?.path ?: (step.folder ?: RelativePath.ROOT).child(
            name = NoteFileName.of(title = step.title) + RelativePath.MARKDOWN_EXTENSION
        )

        // Made empty for a template, which brings its own title: "# Meeting with Ana" came twice (the user suite).
        val text = draft?.text ?: if (step.template != null) "" else "# ${step.title}\n"

        val created = create(
            path = path,
            text = defaults?.on(text = text) ?: text
        )

        if (created is Outcome.Failure) return created

        val template = step.template ?: return created

        val applied = applyTemplate(
            vaultPath = vaultPath,
            note = path,
            template = template,
            on = step.due?.let { CalendarDate.ofIso(text = it) }
        )

        // A template that could not be read leaves the note its title, never empty (review of #214).
        if (applied is Outcome.Failure) {
            noteContentStore.write(
                vaultPath = vaultPath,
                path = path,
                content = "# ${step.title}\n"
            )
        }

        // Undo compares with the text the template made, or a note made from one stayed after Undo (A11).
        noteContentStore
            .read(vaultPath = vaultPath, path = path)
            ?.let { journal.madeTexts[path] = it }

        return created
    }

    suspend fun createDrafts(step: ActionStep): Outcome<Unit, ActionProblem> {
        step.content.forEach { draft ->
            // A note the chat writes starts with the properties every new note has, as one made by hand; a chart
            // is no note.
            val isNote = draft.path.isMarkdown
            val text = if (isNote) defaults?.on(text = draft.text) ?: draft.text else draft.text
            val created = create(path = draft.path, text = text)
            if (created is Outcome.Failure) return created
        }

        return Outcome.Success(value = Unit)
    }

    suspend fun createFolder(folder: RelativePath): Outcome<Unit, ActionProblem> {
        // A folder named "../.." would be made outside the vault.
        val unmade = ActionProblem.UnknownFolder(folder.value)
        if (!folder.isInside) return Outcome.Failure(error = unmade)

        // The folders above it too, from the top: a new folder typed "Frogs/Tadpoles" is made with Frogs.
        val missing = generateSequence(seed = folder) { it.parent }
            .filterNot { it.isRoot }
            .toList()
            .asReversed()
            .filterNot { noteFileOperations.exists(vaultPath = vaultPath, path = it) }

        // A folder not made fails the step, which said done with no folder (code review 2026-12-11).
        missing.forEach {
            val made = noteFileOperations.createFolder(vaultPath = vaultPath, path = it)
            if (made is Outcome.Failure) return Outcome.Failure(error = unmade)
            journal.createdFolders += it
        }

        return Outcome.Success(value = Unit)
    }

    private suspend fun create(path: RelativePath, text: String): Outcome<Unit, ActionProblem> {
        if (!path.isInside) return Outcome.Failure(error = ActionProblem.UnknownFolder(path.value))

        path
            .parent
            ?.takeUnless { it.isRoot }
            ?.let { createFolder(folder = it) }

        val isTaken = noteFileOperations.exists(vaultPath = vaultPath, path = path)

        if (isTaken) return Outcome.Failure(error = ActionProblem.Exists(path = path))

        val written = noteContentStore.write(vaultPath = vaultPath, path = path, content = text)

        val unwritable = ActionProblem.UnknownFolder(path.value)
        if (written is Outcome.Failure) return Outcome.Failure(unwritable)

        journal.created += path
        journal.madeTexts[path] = text

        // Taken back only as it was written: a note the person changed since is theirs, and stays.
        journal.undoSteps += { vault ->
            val now = noteContentStore.read(vaultPath = vault, path = path)

            if (now == journal.madeTexts[path]) {
                val trashed = trash.moveToTrash(vaultPath = vault, path = path)
                if (trashed is Outcome.Failure) throw UndoFailed()
            }
        }

        return Outcome.Success(value = Unit)
    }

    /** Adds [text] to each of [notes] where [placed] puts it: as a paragraph at the end, unless told otherwise. */
    suspend fun append(
        notes: List<RelativePath>,
        text: String,
        placed: (before: String, added: String) -> String = AppendedText::of
    ): Outcome<Unit, ActionProblem> {
        if (notes.isEmpty()) return Outcome.Failure(error = ActionProblem.UnknownNote(name = ""))

        notes.forEach { path ->
            val before = noteContentStore.read(
                vaultPath = vaultPath,
                path = path
            ) ?: return Outcome.Failure(ActionProblem.UnknownNote(path.nameWithoutExtension))

            val after = placed(before, text)

            val written = rewritten(
                rewrite = NoteRewrite(path = path, original = before, updated = after)
            )

            if (written is Outcome.Failure) return written
        }

        return Outcome.Success(value = Unit)
    }

    /** A step of no kind above: the chat's memory written (`docs/agent-memory.md`); else shown, not written. */
    suspend fun otherwise(step: ActionStep): Outcome<Unit, ActionProblem> =
        if (step.kind.isMemory) {
            remembered(step = step)
        } else {
            Outcome.Success(value = Unit)
        }

    /** A line put into the chat's memory, or taken out of it (`docs/agent-memory.md`); the note made when missing. */
    suspend fun remembered(step: ActionStep): Outcome<Unit, ActionProblem> {
        val path = VaultGuide.MEMORY
        val line = step.text.orEmpty()

        val before = noteContentStore.read(vaultPath = vaultPath, path = path)

        val after = if (step.kind == ActionKind.FORGET) {
            MemoryEdit.forgotten(
                note = before.orEmpty(),
                line = line
            )
        } else {
            MemoryEdit.remembered(
                note = before.orEmpty(),
                line = line,
                section = MemorySection.of(heading = step.property.orEmpty()),
                origin = step.value.orEmpty()
            )
        }

        if (before == null) {
            return create(path = path, text = after)
        }

        if (after == before) return Outcome.Success(value = Unit)

        return rewritten(
            rewrite = NoteRewrite(path = path, original = before, updated = after)
        )
    }

    // The note's tasks as they are now, not as the plan's index saw them: a task added before is found (T15).
    suspend fun completeTask(step: ActionStep): Outcome<Unit, ActionProblem> {
        val path = step.notes.firstOrNull()

        val text = path?.let {
            noteContentStore.read(vaultPath = vaultPath, path = it)
        } ?: return Outcome.Failure(ActionProblem.UnknownTask(step.text.orEmpty()))

        val done = finder.completeTask(
            vaultPath = vaultPath,
            step = step,
            tasks = CurrentTasks.of(text = text)
        )

        return when (done) {
            is Outcome.Success -> {
                record(rewrite = done.value)
                Outcome.Success(value = Unit)
            }

            is Outcome.Failure -> {
                Outcome.Failure(error = done.error)
            }
        }
    }

    // The line found again in the note as it is now, by its words: one the person changed since the card is still
    // found, and none or several alike fail the plan, not a guess (4.2). Undo writes the line back.
    suspend fun changeLine(step: ActionStep): Outcome<Unit, ActionProblem> {
        val unknown = Outcome.Failure(error = ActionProblem.UnknownLine(text = step.line.orEmpty()))
        val path = step.notes.firstOrNull() ?: return unknown

        val before = noteContentStore.read(vaultPath = vaultPath, path = path) ?: return unknown

        val old = step.line.orEmpty()

        val after = if (step.kind == ActionKind.REMOVE_LINE) {
            LineEdit.removed(text = before, old = old)
        } else {
            LineEdit.changed(
                text = before,
                old = old,
                new = step.text.orEmpty()
            )
        } ?: return unknown

        return rewritten(
            rewrite = NoteRewrite(path = path, original = before, updated = after)
        )
    }

    /**
     * A note's text written again as the card shows it (`rewrite_note`), its properties as they are on disk now;
     * Undo writes the note back as it was.
     */
    suspend fun rewriteNote(step: ActionStep): Outcome<Unit, ActionProblem> {
        val path = step.notes.firstOrNull()
        val name = path?.nameWithoutExtension.orEmpty()
        val unknown = Outcome.Failure(ActionProblem.UnknownNote(name = name))
        val body = step.content.firstOrNull()?.text
        if (path == null || body == null) return unknown
        val before = noteContentStore.read(vaultPath = vaultPath, path = path) ?: return unknown
        val document = NoteDocument.fromText(text = before)

        // Edited since the card was made, the note would lose what was written meanwhile: nothing is written.
        val isChanged = step.line != null && document.body != step.line
        if (isChanged) return Outcome.Failure(ActionProblem.NoteChanged(name = name))

        val after = document.copy(body = body).toText()

        return rewritten(
            rewrite = NoteRewrite(path = path, original = before, updated = after)
        )
    }

    /** A chart drawn again, written over its file as the card showed it: never over a change made since. */
    suspend fun redrawChart(step: ActionStep): Outcome<Unit, ActionProblem> {
        val draft = step.content.firstOrNull()
        val before = step.line
        val name = draft?.path?.name?.removeSuffix(suffix = ChartFile.EXTENSION).orEmpty()
        val unknown = Outcome.Failure(ActionProblem.UnknownNote(name = name))
        if (draft == null || before == null) return unknown
        val redrawn = NoteRewrite(path = draft.path, original = before, updated = draft.text)
        return rewritten(rewrite = redrawn, name = name)
    }

    // A note that cannot be read fails the plan: a tag on a note moved away was written nowhere, and said done (A6).
    // A property not written fails it as every other write does: the note changed meanwhile, or the disk refused
    // (code review 2026-12-11); a tag gives no answer for that, as it gives none for a tag the note already had.
    suspend fun setProperty(step: ActionStep): Outcome<Unit, ActionProblem> {
        step.notes.forEach { path ->
            val name = path.nameWithoutExtension

            noteContentStore.read(
                vaultPath = vaultPath,
                path = path
            ) ?: return Outcome.Failure(ActionProblem.UnknownNote(name = name))

            val written = finder.setProperty(
                vaultPath = vaultPath,
                step = step,
                path = path,
                notes = notes
            )

            val done = written?.let { recorded(written = it, name = name) }
            if (done is Outcome.Failure) return done
        }

        return Outcome.Success(value = Unit)
    }

    /**
     * [rewrite] written only while the note is as it was read, and kept for Undo: one changed meanwhile is left
     * alone and fails the plan as the note [name] changed, one the disk refused as not written; never said done.
     */
    private suspend fun rewritten(
        rewrite: NoteRewrite,
        name: String = rewrite.path.nameWithoutExtension
    ): Outcome<Unit, ActionProblem> = recorded(
        written = applyLinkUpdates.writeIfUnchanged(vaultPath = vaultPath, rewrite = rewrite),
        name = name
    )

    /** A write's result as the plan's: what was written kept for Undo, or why the note [name] was not. */
    private fun recorded(
        written: Outcome<NoteRewrite, RewriteProblem>,
        name: String
    ): Outcome<Unit, ActionProblem> = when (written) {
        is Outcome.Success -> {
            record(rewrite = written.value)
            Outcome.Success(value = Unit)
        }

        is Outcome.Failure -> {
            val problem = when (written.error) {
                RewriteProblem.Changed -> ActionProblem.NoteChanged(name = name)
                RewriteProblem.NotWritten -> ActionProblem.NotWritten(name = name)
            }

            Outcome.Failure(error = problem)
        }
    }

    /**
     * Keeps a change already written, so Undo writes it back unless the note changed again; one not written back is
     * a step of Undo that failed, never counted as done (code review 2026-12-11).
     */
    private fun record(rewrite: NoteRewrite) {
        journal.changed += rewrite.path

        journal.undoSteps += { vault ->
            val written = applyLinkUpdates.ifUnchanged(
                vaultPath = vault,
                rewrite = rewrite.reversed()
            )

            if (written == null) throw UndoFailed()
        }
    }
}
