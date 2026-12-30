package app.notekea.core.notes.data

import com.ghost.serialization.annotations.GhostSerialization

/** A field the plugin leaves out is null. */
@GhostSerialization
data class ObsidianDailyNotes(
    val folder: String? = null,
    val format: String? = null,
    val template: String? = null
)
