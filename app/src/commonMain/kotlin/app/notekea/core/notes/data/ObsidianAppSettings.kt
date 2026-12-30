package app.notekea.core.notes.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class ObsidianAppSettings(val attachmentFolderPath: String? = null)
