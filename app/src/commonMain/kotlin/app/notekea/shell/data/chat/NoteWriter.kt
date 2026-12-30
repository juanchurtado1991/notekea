package app.notekea.shell.data.chat

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.ChartFile
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.memory.domain.MemoryEdit
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.createMissingFolders
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.links.RewriteProblem
import app.notekea.core.notes.domain.properties.NewNoteDefaults
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.NoteFileName
import app.notekea.feature.chat.domain.skill.VaultGuide
import app.notekea.feature.chat.domain.writing.AppendedText
import app.notekea.feature.chat.domain.writing.LineEdit
import app.notekea.feature.tree.domain.files.ApplyTemplateUseCase
import app.notekea.feature.tree.domain.files.Trash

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

        // A template brings its own title, so the note starts empty or the title comes twice.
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

        // A note whose template failed is removed, unless the person wrote in it meanwhile.
        val isUnfilled = applied is Outcome.Failure && noteContentStore.read(vaultPath, path) == made
        if (isUnfilled) return Outcome.Failure(ActionProblem.UnknownNote(template.nameWithoutExtension))

        // Undo compares with the template's text, or the note would stay after Undo.
        if (applied is Outcome.Success) {
            noteContentStore
                .read(vaultPath, path)
                ?.let { journal.madeTexts[path] = it }
        }

        return Outcome.Success(Unit)
    }

    suspend fun createDrafts(step: ActionStep): Outcome<Unit, ActionProblem> {
        step.content.forEach { draft ->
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

        val failed = createMissingFolders(noteFileOperations, vaultPath, folder) { made ->
            journal.undoable(made.value) { vault -> noteFileOperations.deleteEmptyFolder(vault, made) }
        }

        val isMade = failed == null && noteFileOperations.exists(vaultPath, folder)
        return if (isMade) Outcome.Success(Unit) else Outcome.Failure(unmade)
    }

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

    fun recordMade(path: RelativePath, text: String) {
        journal.created += path
        journal.madeTexts[path] = text

        journal.undoable(path.bare()) { vault ->
            when (noteContentStore.read(vault, path)) {
                null -> !noteFileOperations.exists(vault, path)
                journal.madeTexts[path] -> trash.moveToTrash(vault, path) is Outcome.Success
                else -> false
            }
        }
    }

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

            val written = rewritten(NoteRewrite(path, before, after))

            if (written is Outcome.Failure) return written
        }

        return Outcome.Success(Unit)
    }

    suspend fun otherwise(step: ActionStep): Outcome<Unit, ActionProblem> = if (step.kind.isMemory) {
        remembered(step)
    } else {
        Outcome.Success(Unit)
    }

    suspend fun remembered(step: ActionStep): Outcome<Unit, ActionProblem> {
        val path = noteFileOperations.placeOf(vaultPath, VaultGuide.MEMORY)
        val line = step.text.orEmpty()

        val before = noteContentStore.read(vaultPath, path)

        val isForgotten = step.kind == ActionKind.FORGET
        if (isForgotten && before == null) return Outcome.Success(Unit)

        val after = if (isForgotten) {
            MemoryEdit.forgotten(before.orEmpty(), line)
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

        return rewritten(NoteRewrite(path, before, after))
    }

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

        return rewritten(NoteRewrite(path, before, after))
    }

    suspend fun rewriteNote(step: ActionStep): Outcome<Unit, ActionProblem> {
        val path = step.notes.firstOrNull()
        val name = path?.nameWithoutExtension.orEmpty()
        val unknown = Outcome.Failure(ActionProblem.UnknownNote(name))
        val body = step.content.firstOrNull()?.text
        if (path == null || body == null) return unknown
        val before = noteContentStore.read(vaultPath, path) ?: return unknown
        val document = NoteDocument.fromText(before)

        // A note edited since the card was made is not written, or those edits would be lost.
        val isChanged = step.line != null && document.body != step.line
        if (isChanged) return Outcome.Failure(ActionProblem.NoteChanged(name))

        val after = document.copy(body = body).toText()

        return rewritten(NoteRewrite(path, before, after))
    }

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

    suspend fun setProperty(
        step: ActionStep,
        isStale: (path: RelativePath, text: String) -> Boolean
    ): Outcome<Unit, ActionProblem> {
        step.notes.forEach { path ->
            val name = path.nameWithoutExtension

            noteContentStore.read(vaultPath, path) ?: return Outcome.Failure(ActionProblem.UnknownNote(name))

            val written = finder.setProperty(vaultPath, step, path) { text ->
                text != journal.leftTexts[path] && isStale(path, text)
            }

            val done = recorded(written, name, step.property.orEmpty())
            if (done is Outcome.Failure) return done
        }

        return Outcome.Success(Unit)
    }

    private suspend fun rewritten(
        rewrite: NoteRewrite,
        name: String = rewrite.path.nameWithoutExtension
    ): Outcome<Unit, ActionProblem> = recorded(applyLinkUpdates.writeIfUnchanged(vaultPath, rewrite), name)

    private suspend fun recorded(
        written: Outcome<NoteRewrite?, RewriteProblem>,
        name: String,
        property: String = ""
    ): Outcome<Unit, ActionProblem> = when (written) {
        is Outcome.Success -> {
            written.value?.let { record(it) }
            Outcome.Success(Unit)
        }

        is Outcome.Failure -> {
            val problem = when (written.error) {
                RewriteProblem.Changed -> ActionProblem.NoteChanged(name)
                RewriteProblem.ValueChanged -> ActionProblem.PropertyChanged(name, property)
                RewriteProblem.NotWritten -> ActionProblem.NotWritten(name)
                RewriteProblem.Unreadable -> ActionProblem.TagsUnreadable(name)
            }

            Outcome.Failure(problem)
        }
    }

    private suspend fun record(rewrite: NoteRewrite) {
        journal.changed += rewrite.path
        journal.leftTexts[rewrite.path] = rewrite.updated

        journal.undoable(rewrite.path.bare()) { vault ->
            val undone = applyLinkUpdates.ifUnchanged(vault, rewrite.reversed())
            if (undone != null) reporter.rewritten(vault, rewrite.path)
            undone != null
        }

        reporter.rewritten(vaultPath, rewrite.path)
    }
}
