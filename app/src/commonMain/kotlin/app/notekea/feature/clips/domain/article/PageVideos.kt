package app.notekea.feature.clips.domain.article

import app.notekea.core.notes.domain.attachments.YouTubeLinks

object PageVideos {
    private const val MAX_VIDEOS = 10
    private val IFRAME = Regex("<iframe\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val LITE = Regex("<lite-youtube\\b[^>]*>", RegexOption.IGNORE_CASE)

    private fun attribute(name: String) = Regex("\\b$name\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')", RegexOption.IGNORE_CASE)

    private val SOURCE = attribute("(?:data-)?src")
    private val TITLE = attribute("title")
    private val VIDEO_ID = attribute("videoid")
    private val PLAY_LABEL = attribute("playlabel")

    fun of(html: String): List<PageVideo> {
        val players = IFRAME.findAll(input = html).mapNotNull { tag ->
            val source = valueOf(tag.value, SOURCE) ?: return@mapNotNull null

            val id = YouTubeLinks.idOf(addressOf(source)) ?: return@mapNotNull null

            PageVideo(id, valueOf(tag.value, TITLE))
        }

        val lite = LITE.findAll(input = html).mapNotNull { tag ->
            val id = valueOf(tag.value, VIDEO_ID) ?: return@mapNotNull null

            PageVideo(id, valueOf(tag.value, PLAY_LABEL))
        }

        return (players + lite)
            .distinctBy { it.id }
            .take(MAX_VIDEOS)
            .toList()
    }

    private fun addressOf(source: String): String = if (source.startsWith("//")) "https:$source" else source

    private fun valueOf(tag: String, attribute: Regex): String? = attribute
        .find(tag)
        ?.groupValues
        ?.drop(n = 1)
        ?.firstOrNull { it.isNotEmpty() }
        ?.replace("&amp;", "&")
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
}
