package app.notekea.editor.domain

import app.notekea.core.notes.domain.RelativePath

interface UnsavedDraftStore {
    suspend fun read(vaultPath: String, note: RelativePath): UnsavedDraft?

    suspend fun write(
        vaultPath: String,
        note: RelativePath,
        draft: UnsavedDraft
    ): Boolean

    suspend fun move(vaultPath: String, from: RelativePath, to: RelativePath)

    suspend fun delete(vaultPath: String, note: RelativePath)
}
