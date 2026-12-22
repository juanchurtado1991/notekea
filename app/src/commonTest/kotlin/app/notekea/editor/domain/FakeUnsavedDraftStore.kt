package app.notekea.editor.domain

import app.notekea.core.notes.domain.RelativePath

/** Drafts in memory, those of every vault together; none can be written while the disk [isFull]. */
class FakeUnsavedDraftStore : UnsavedDraftStore {
    val drafts = mutableMapOf<RelativePath, UnsavedDraft>()
    var isFull = false

    override suspend fun read(vaultPath: String, note: RelativePath): UnsavedDraft? = drafts[note]

    override suspend fun write(
        vaultPath: String,
        note: RelativePath,
        draft: UnsavedDraft
    ): Boolean {
        if (!isFull) drafts[note] = draft
        return !isFull
    }

    override suspend fun delete(vaultPath: String, note: RelativePath) {
        drafts -= note
    }
}
