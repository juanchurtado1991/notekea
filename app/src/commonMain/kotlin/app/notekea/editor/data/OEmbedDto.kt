package app.notekea.editor.data

import com.ghost.serialization.annotations.GhostName
import com.ghost.serialization.annotations.GhostSerialization

/** YouTube's oEmbed answer for a pasted link's card; a field it leaves out is null. */
@GhostSerialization
data class OEmbedDto(
    val title: String? = null,
    @GhostName("thumbnail_url") val thumbnailUrl: String? = null
)
