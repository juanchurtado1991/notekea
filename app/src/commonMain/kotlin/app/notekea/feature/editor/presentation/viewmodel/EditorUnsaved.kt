package app.notekea.feature.editor.presentation.viewmodel

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.text.KeepUnsavedTextUseCase
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.feature.editor.domain.note.UnsavedDraft
import app.notekea.feature.editor.domain.note.UnsavedDraftStore
import app.notekea.feature.editor.presentation.model.EditorConflict
import app.notekea.feature.editor.presentation.model.EditorVaultEffect

/** What even the draft store cannot take stays in memory, and closing asks first. */
internal class EditorUnsaved(
    private val host: EditorHost,
    private val vaultPath: String,
    private val keepUnsavedText: KeepUnsavedTextUseCase,
    private val draftStore: UnsavedDraftStore
) {
    private val inMemory = mutableMapOf<RelativePath, UnsavedDraft>()

    private var openDraft: RelativePath? = null
    private var lastKept: Pair<RelativePath, String>? = null

    private var askedDraft: UnsavedDraft? = null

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

    suspend fun keepAsDraft(path: RelativePath, document: NoteDocument, basedOn: String?) {
        val text = document.toText()
        if (lastKept != path to text) keepOpenDraft(path, text, basedOn)
    }

    private suspend fun keepOpenDraft(path: RelativePath, text: String, basedOn: String?) {
        val asked = askedDraft?.takeIf { host.state.value.hasConflict }
        keepDraft(path, UnsavedDraft(text, if (asked == null) basedOn else asked.basedOn))
        openDraft = path
    }

    suspend fun follow(from: RelativePath, to: RelativePath) {
        openDraft = openDraft?.rebased(from, to)
        val moved = inMemory.filterKeys { it.isWithin(from) }
        inMemory -= moved.keys
        inMemory += moved.mapKeys { it.key.rebased(from, to) }
        draftStore.move(vaultPath, from, to)
    }

    suspend fun forget() {
        lastKept = null
        askedDraft = null
        val path = openDraft ?: return
        openDraft = null
        inMemory -= path
        draftStore.delete(vaultPath, path)
    }

    suspend fun isAllKept(): Boolean {
        inMemory.toList().forEach { (path, draft) -> keepDraft(path, draft) }
        return inMemory.isEmpty()
    }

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
