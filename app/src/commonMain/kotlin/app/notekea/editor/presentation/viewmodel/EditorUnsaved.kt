package app.notekea.editor.presentation.viewmodel

import app.notekea.core.notes.domain.KeepUnsavedTextUseCase
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.domain.UnsavedDraft
import app.notekea.editor.domain.UnsavedDraftStore
import app.notekea.editor.presentation.model.EditorConflict
import app.notekea.editor.presentation.model.EditorVaultEffect

/**
 * What the editor could not save on leaving a note goes to a copy beside it ([KeepUnsavedTextUseCase]); when that
 * fails, and while the note is still open, to a draft outside the vault ([UnsavedDraftStore]), shown when it opens
 * again, asking first if the file changed since. What not even the draft store takes stays in memory, and closing asks
 * first ([isAllKept]).
 */
internal class EditorUnsaved(
    private val host: EditorHost,
    private val vaultPath: String,
    private val keepUnsavedText: KeepUnsavedTextUseCase,
    private val draftStore: UnsavedDraftStore
) {
    private val inMemory = mutableMapOf<RelativePath, UnsavedDraft>()

    // The note whose draft is the open one's.
    private var openDraft: RelativePath? = null
    private var lastKept: Pair<RelativePath, String>? = null

    // The draft the open note came back with over another text: until that is answered, it is still over its own.
    private var askedDraft: UnsavedDraft? = null

    /**
     * Keeps [document], the unsaved note at [path], written over the file's text [basedOn]; the same text is kept only
     * once.
     */
    suspend fun keep(path: RelativePath, document: NoteDocument, basedOn: String?) {
        val text = document.toText()
        if (lastKept == path to text) return

        val copy = keepUnsavedText(vaultPath, path, text).valueOrNull()

        if (copy == null) {
            keepOpenDraft(path, text, basedOn)
        } else {
            forget()
        }

        lastKept = path to text

        host.emitToVault(EditorVaultEffect.UnsavedKept(path, copy))
    }

    /** The text of the note at [path], still open and unsaved, as [keep] takes it, without a copy nor telling. */
    suspend fun keepAsDraft(path: RelativePath, document: NoteDocument, basedOn: String?) {
        val text = document.toText()
        if (lastKept != path to text) keepOpenDraft(path, text, basedOn)
    }

    private suspend fun keepOpenDraft(path: RelativePath, text: String, basedOn: String?) {
        val asked = askedDraft?.takeIf { host.state.value.hasConflict }
        keepDraft(path, UnsavedDraft(text, if (asked == null) basedOn else asked.basedOn))
        openDraft = path
    }

    /** The drafts of the note at [from], or of those in that folder, are of the notes now at [to]. */
    suspend fun follow(from: RelativePath, to: RelativePath) {
        openDraft = openDraft?.rebased(from, to)
        val moved = inMemory.filterKeys { it.isWithin(from) }
        inMemory -= moved.keys
        inMemory += moved.mapKeys { it.key.rebased(from, to) }
        draftStore.move(vaultPath, from, to)
    }

    /** Nothing of the open note is unsaved anymore. */
    suspend fun forget() {
        lastKept = null
        askedDraft = null
        val path = openDraft ?: return
        openDraft = null
        inMemory -= path
        draftStore.delete(vaultPath, path)
    }

    /** Whether everything unsaved is on the disk somewhere, trying once more what was not. */
    suspend fun isAllKept(): Boolean {
        inMemory.toList().forEach { (path, draft) -> keepDraft(path, draft) }
        return inMemory.isEmpty()
    }

    /**
     * The whole text kept for the note at [path], now the open one, until it is saved. When the file, now [onDisk], no
     * longer holds the text the draft was kept over, the conflict is raised so no save replaces it.
     */
    suspend fun draftOf(path: RelativePath, onDisk: String?): String? {
        openDraft = null
        askedDraft = null
        val draft = inMemory[path] ?: draftStore.read(vaultPath, path) ?: return null
        openDraft = path

        if (draft.basedOn != onDisk) {
            askedDraft = draft
            host.reduce { it.copy(conflict = EditorConflict(onDisk)) }
        }

        return draft.text
    }

    private suspend fun keepDraft(path: RelativePath, draft: UnsavedDraft) {
        if (draftStore.write(vaultPath, path, draft)) inMemory -= path else inMemory[path] = draft
    }
}
