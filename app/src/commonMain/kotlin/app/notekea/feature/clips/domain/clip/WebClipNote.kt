package app.notekea.feature.clips.domain.clip

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.TitleAsFileName
import app.notekea.core.notes.domain.attachments.YouTubeLinks
import app.notekea.core.notes.domain.files.WebSourcesFolder
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.feature.clips.domain.update.WebSourceNote

object WebClipNote {
    val FOLDER = WebSourcesFolder.PATH
    private const val MAX_NAME = 80
    private const val UNTITLED = "Web page"
    const val ORIGINAL = WebSourcesFolder.ORIGINAL_HEADING
    const val CLIPPED = "clipped: "

    const val ARTICLE = "article-hash: "
    const val LEVELS = "levels: "

    const val PART_LOADED = "This page had not finished loading when it was clipped: part of it may be missing."

    private val BRACKETS = Regex("[\\[\\]]")

    fun pathOf(title: String): RelativePath = FOLDER.child("${nameOf(title)}${RelativePath.MARKDOWN_EXTENSION}")

    fun nameOf(title: String): String = TitleAsFileName.of(title, StringPatterns.SPACE, MAX_NAME).ifEmpty { UNTITLED }

    fun textOf(
        clip: WebClip,
        today: String,
        before: String = "",
        levels: Int = 1
    ): String = WebSourceNote.marked(written(clip, today, before, levels))

    private fun written(
        clip: WebClip,
        today: String,
        before: String,
        levels: Int
    ): String = buildString {
        append(FrontmatterBlocks.DELIMITER).append('\n')
        append("source: \"").append(clip.url.replace("\"", "%22")).append("\"\n")

        if (levels > 1) append(LEVELS).append(levels).append('\n')

        append(CLIPPED)
            .append(today)
            .append('\n')
            .append(FrontmatterBlocks.DELIMITER)
            .append("\n\n")

        append("# ").append(clip.title).append("\n\n")
        if (!clip.isWhole) append(PART_LOADED).append("\n\n")
        if (clip.notes.isNotBlank()) append(clip.notes.trim()).append("\n\n")
        if (before.isNotBlank()) append(before.trim()).append("\n\n")

        if (clip.videos.isNotEmpty()) {
            append(WebSourcesFolder.VIDEOS_HEADING).append("\n\n")

            clip.videos.forEach { video ->
                val title = video.title
                    ?.replace(BRACKETS, " ")
                    ?.trim()
                    .orEmpty()

                append("![")
                    .append(title)
                    .append("](")
                    .append(YouTubeLinks.pageOf(video.id))
                    .append(")\n\n")
            }
        }

        append(ORIGINAL).append("\n\n")

        append(clip.article.text.trim()).append('\n')
    }
}
