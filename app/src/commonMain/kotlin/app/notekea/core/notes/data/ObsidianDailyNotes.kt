package app.notekea.core.notes.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class ObsidianDailyNotes(
    val folder: String? = null,
    val format: String? = null,
    val template: String? = null
)
