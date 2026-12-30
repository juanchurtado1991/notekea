package app.notekea.core.notes.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class ObsidianTemplates(
    val folder: String? = null,
    val dateFormat: String? = null,
    val timeFormat: String? = null
)
