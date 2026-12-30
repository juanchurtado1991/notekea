package app.notekea.core.notes.domain

import kotlin.time.Instant

/** [size] and modifiedAt tell whether cached metadata is fresh; null means read again. */
data class NoteFile(
    val path: RelativePath,
    val size: Long?,
    val modifiedAt: Instant?
)
