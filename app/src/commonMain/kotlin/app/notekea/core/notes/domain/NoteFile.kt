package app.notekea.core.notes.domain

import kotlin.time.Instant

/**
 * [size] and [modifiedAt] tell whether a note's metadata is fresh; null when unknown (or the size when the note could
 * not be read), so it is read again.
 */
data class NoteFile(
    val path: RelativePath,
    val size: Long?,
    val modifiedAt: Instant?
)
