package app.notekea.clips.domain

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.WebSourcesFolder
import app.notekea.core.notes.domain.YouTubeLinks

/**
 * A clip as the note it becomes: `Web sources/<title>.md`, with the properties `source` and `clipped`, the notes, the
 * page's YouTube videos under `## Videos`, and the article under `## Original text`, kept if the page goes away.
 */
object WebClipNote {
    val FOLDER = WebSourcesFolder.PATH
    private const val MAX_NAME = 80
    private val UNSAFE = Regex(pattern = "[\\\\/:*?\"<>|#^\\[\\]]")
    const val ORIGINAL = WebSourcesFolder.ORIGINAL_HEADING
    const val CLIPPED = "clipped: "
    const val LEVELS = "levels: "
    private const val VIDEOS = "## Videos"

    // A title's brackets would end its embed's alt text early.
    private val BRACKETS = Regex(pattern = "[\\[\\]]")

    /** The note's path in [FOLDER], from the clip's title, made safe for a file name. */
    fun pathOf(title: String): RelativePath =
        FOLDER.child(name = "${nameOf(title = title)}${RelativePath.MARKDOWN_EXTENSION}")

    /** [title] as a file or folder name: no character a file system or a link refuses, at most [MAX_NAME] long. */
    fun nameOf(title: String): String = title
        .replace(UNSAFE, " ")
        .replace(Regex(pattern = "\\s+"), " ")
        .trim()
        .take(n = MAX_NAME)
        .ifEmpty { "Web page" }

    /**
     * [title] with " [number]" after it ("Overview 2"). A title too long for a name is cut first, so the number always
     * reaches the name: cut after it, every number gave one name and the search for a free one never ended.
     */
    fun numberedTitleOf(title: String, number: Int): String {
        val suffix = " $number"
        val numbered = title + suffix
        val isNumberKept = nameOf(title = numbered) == nameOf(title = title) + suffix

        return if (isNumberKept) {
            numbered
        } else {
            nameOf(title = title).take(n = MAX_NAME - suffix.length).trimEnd() + suffix
        }
    }

    /** The note's text; [today] is the date it was clipped (YYYY-MM-DD); [before] goes above the original text. */
    fun textOf(
        clip: WebClip,
        today: String,
        before: String = "",
        levels: Int = 1
    ): String = buildString {
        append("---\nsource: \"").append(clip.url.replace("\"", "%22")).append("\"\n")

        // How deep its section's links were followed, so an update follows them as deep again.
        if (levels > 1) append(LEVELS).append(levels).append('\n')
        append(CLIPPED).append(today).append("\n---\n\n")
        append("# ").append(clip.title).append("\n\n")
        if (clip.notes.isNotBlank()) append(clip.notes.trim()).append("\n\n")
        if (before.isNotBlank()) append(before.trim()).append("\n\n")

        // Each video the page plays, as its card (`![Title](https://www.youtube.com/watch?v=…)`).
        if (clip.videos.isNotEmpty()) {
            append(VIDEOS).append("\n\n")

            clip.videos.forEach { video ->
                val title = video.title?.replace(BRACKETS, " ")?.trim().orEmpty()

                append("![")
                    .append(title)
                    .append("](")
                    .append(YouTubeLinks.pageOf(id = video.id))
                    .append(")\n\n")
            }
        }

        append(ORIGINAL).append("\n\n")

        append(
            clip.article.text.trim()
        ).append('\n')
    }
}
