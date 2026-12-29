package app.notekea.editor.domain

import app.notekea.core.notes.domain.RelativePath

/** The last copy of what could be written neither to a note nor beside it, kept outside its vault; one per note. */
interface UnsavedDraftStore {
    suspend fun read(vaultPath: String, note: RelativePath): UnsavedDraft?

    /** Whether [draft] is on the disk; it replaces the one before. */
    suspend fun write(
        vaultPath: String,
        note: RelativePath,
        draft: UnsavedDraft
    ): Boolean

    /** Every draft of the note at [from], or of a note in that folder, is of the one now at [to]. */
    suspend fun move(vaultPath: String, from: RelativePath, to: RelativePath)

    suspend fun delete(vaultPath: String, note: RelativePath)
}
