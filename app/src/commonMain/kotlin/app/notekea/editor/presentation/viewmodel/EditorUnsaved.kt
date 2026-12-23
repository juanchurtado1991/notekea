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
 * fails, to a draft outside the vault ([UnsavedDraftStore]), shown when the note opens again, asking first if the file
 * changed since. What not even the draft store takes stays in memory, and closing asks first ([isAllKept]).
 */
internal class EditorUnsaved(
    private val host: EditorHost,
    private val vaultPath: String,
    private val keepUnsavedText: KeepUnsavedTextUseCase,
    private val draftStore: UnsavedDraftStore
) {
    private val inMemory = mutableMapOf<RelativePath, UnsavedDraft>()

    // The draft of the open note, under the path it was kept for even if the note moved since.
    private var openDraft: RelativePath? = null
    private var lastKept: Pair<RelativePath, String>? = null

    /**
     * Keeps [document], the unsaved note at [path], written over the file's text [basedOn]; the same text is kept only
     * once.
     */
    suspend fun keep(path: RelativePath, document: NoteDocument, basedOn: String?) {
        val text = document.toText()
        if (lastKept == path to text) return

        val copy = keepUnsavedText(vaultPath, path, text).valueOrNull()

        if (copy == null) {
            keepDraft(path, UnsavedDraft(text, basedOn))
            openDraft = path
        } else {
            forget()
        }

        lastKept = path to text

        host.emitToVault(EditorVaultEffect.UnsavedKept(path, copy))
    }

    /** Nothing of the open note is unsaved anymore. */
    suspend fun forget() {
        lastKept = null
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
        val draft = inMemory[path] ?: draftStore.read(vaultPath, path) ?: return null
        openDraft = path

        if (draft.basedOn != onDisk) {
            host.reduce { it.copy(conflict = EditorConflict(onDisk)) }
        }

        return draft.text
    }

    private suspend fun keepDraft(path: RelativePath, draft: UnsavedDraft) {
        if (draftStore.write(vaultPath, path, draft)) inMemory -= path else inMemory[path] = draft
    }
}
