package app.notekea.core.notes.domain.files

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NoteMetadata
import kotlin.time.Instant

object NoteFixtures {
    const val VAULT = "/home/ana/Notes"
    private const val BASE_MILLIS = 1_800_000_000_000L
    private const val SIZE = 100L

    fun file(
        path: String,
        modifiedOffsetMillis: Long = 0L,
        size: Long? = SIZE
    ): NoteFile = NoteFile(
        RelativePath(path),
        size,
        Instant.fromEpochMilliseconds(BASE_MILLIS + modifiedOffsetMillis)
    )

    fun entry(
        path: String,
        modifiedOffsetMillis: Long = 0L,
        metadata: NoteMetadata = NoteMetadata.NONE
    ): NoteEntry = NoteEntry(file(path, modifiedOffsetMillis), metadata)

    fun path(value: String): RelativePath = RelativePath(value)

    fun tags(vararg values: String): NoteMetadata = NoteMetadata.NONE.copy(values.toList())
}
