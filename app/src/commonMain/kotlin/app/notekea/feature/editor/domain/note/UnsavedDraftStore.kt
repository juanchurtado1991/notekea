package app.notekea.feature.editor.domain.note

import app.notekea.core.common.files.RelativePath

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
