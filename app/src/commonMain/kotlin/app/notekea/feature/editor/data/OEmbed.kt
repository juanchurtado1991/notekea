package app.notekea.feature.editor.data

import com.ghost.serialization.annotations.GhostName
import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class OEmbed(
    val title: String? = null,
    @GhostName("thumbnail_url") val thumbnailUrl: String? = null
)
