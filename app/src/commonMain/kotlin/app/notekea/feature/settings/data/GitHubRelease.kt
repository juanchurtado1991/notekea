package app.notekea.feature.settings.data

import com.ghost.serialization.annotations.GhostName
import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class GitHubRelease(
    @GhostName("tag_name") val tagName: String
)
