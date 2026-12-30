package app.notekea.feature.meetings.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class StoredMeeting(
    val vaultPath: String,
    val startedAtMillis: Long,
    val note: String? = null
)
