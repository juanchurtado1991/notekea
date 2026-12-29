package app.notekea.clips.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.files.TitleAsFileName
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.WebSourcesFolder
import app.notekea.core.notes.domain.YouTubeLinks
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks

/**
 * A clip as the note it becomes: `Web sources/<title>.md`, with the properties `source`, `article-hash` and `clipped`,
 * the notes, the page's YouTube videos under `## Videos`, and the article under `## Original text`, kept if the page
 * goes away.
 */
object WebClipNote {
    val FOLDER = WebSourcesFolder.PATH
    private const val MAX_NAME = 80
    private const val UNTITLED = "Web page"
    const val ORIGINAL = WebSourcesFolder.ORIGINAL_HEADING
    const val CLIPPED = "clipped: "

    /** The mark of the article as it was clipped ([WebSourceNote.marked]). */
    const val ARTICLE = "article-hash: "
    const val LEVELS = "levels: "

    /** Under the title of a page that had not loaded whole ([WebClip.isWhole]), until an update reads all of it. */
    const val PART_LOADED = "> This page had not finished loading when it was clipped: part of it may be missing."

    // A title's brackets would end its embed's alt text early.
    private val BRACKETS = Regex("[\\[\\]]")

    /** The note's path in [FOLDER], from the clip's title, made safe for a file name. */
    fun pathOf(title: String): RelativePath = FOLDER.child("${nameOf(title)}${RelativePath.MARKDOWN_EXTENSION}")

    /** [title] as a file or folder name ([TitleAsFileName]), at most [MAX_NAME] long. */
    fun nameOf(title: String): String = TitleAsFileName.of(title, StringPatterns.SPACE, MAX_NAME).ifEmpty { UNTITLED }

    /** The note's text; [today] is the date it was clipped (YYYY-MM-DD); [before] goes above the original text. */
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

        // How deep its section's links were followed, so an update follows them as deep again.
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

        // Each video the page plays, as its card (`![Title](https://www.youtube.com/watch?v=…)`).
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

        append(
            clip.article.text.trim()
        ).append('\n')
    }
}
