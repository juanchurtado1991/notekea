package app.notekea.chat.domain.actions

/**
 * A note's title as its file's name: the characters no system allows in one are left out. One rule for the plan's
 * checks and for the writer, so a later step finds a new note where it is written ("Ideas?" is `Ideas.md`).
 */
object NoteFileName {
    private const val UNTITLED = "Untitled"
    private val FORBIDDEN = Regex(pattern = "[\\\\/:*?\"<>|#^\\[\\]]")

    fun of(title: String?): String = title
        .orEmpty()
        .replace(FORBIDDEN, "")
        .trim()
        .ifEmpty { UNTITLED }

    /**
     * The name a rename to [title] gives, as a new note's is made, without the ".md" the rename adds itself: "Ideas.md"
     * was registered as "Ideas.md.md", and a name the writer refuses failed only at Do it (the review of 2026-12-19,
     * T7).
     */
    fun renamed(title: String): String {
        val trimmed = title.trim()
        val isMarkdown = trimmed.endsWith(suffix = MARKDOWN, ignoreCase = true)
        val name = if (isMarkdown) trimmed.dropLast(n = MARKDOWN.length) else trimmed
        return of(title = name)
    }

    private const val MARKDOWN = ".md"
}
