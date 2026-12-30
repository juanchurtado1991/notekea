package app.notekea.core.notes.data

import com.ghost.serialization.annotations.GhostSerialization

/** Only the field Notekea reads. */
@GhostSerialization
data class ObsidianAppSettings(val attachmentFolderPath: String? = null)
