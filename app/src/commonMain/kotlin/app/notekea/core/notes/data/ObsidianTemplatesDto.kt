package app.notekea.core.notes.data

import com.ghost.serialization.annotations.GhostSerialization

/** A field the plugin leaves out is null. */
@GhostSerialization
data class ObsidianTemplatesDto(
    val folder: String? = null,
    val dateFormat: String? = null,
    val timeFormat: String? = null
)
