package app.notekea.feature.meetings.domain

import app.notekea.core.common.files.RelativePath
import kotlin.time.Duration
import kotlin.time.Instant

/** A meeting whose sound is kept. [note] is where it was written, or null while it is not. */
data class Meeting(
    val id: String,
    val vaultPath: String,
    val startedAt: Instant,
    val length: Duration,
    val sizeBytes: Long,
    val note: RelativePath? = null
) {
    val vaultName: String get() = vaultPath.trimEnd(*SEPARATORS).substringAfterLast('/').substringAfterLast('\\')

    private companion object {
        val SEPARATORS = charArrayOf('/', '\\')
    }
}
