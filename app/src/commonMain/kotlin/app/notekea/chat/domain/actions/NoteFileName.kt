package app.notekea.chat.domain.actions

import app.notekea.core.domain.files.ValidateFileNameUseCase

/**
 * A note's title as its file's name: the characters no system allows in one are left out. One rule for the plan's
 * checks and for the writer, so a later step finds a new note where it is written ("Ideas?" is `Ideas.md`).
 */
object NoteFileName {
    private const val UNTITLED = "Untitled"
    private val FORBIDDEN = ValidateFileNameUseCase.NOTE_NAME_BREAKERS

    fun of(title: String?): String = title
        .orEmpty()
        .replace(FORBIDDEN, "")
        .trim()
        .ifEmpty { UNTITLED }

    /**
     * The name a rename to [title] gives, as a new note's is made, without the ".md" the rename adds itself: "Ideas.md"
     * is not "Ideas.md.md", and a name the writer refuses fails before Do it.
     */
    fun renamed(title: String): String {
        val trimmed = title.trim()
        val isMarkdown = trimmed.endsWith(suffix = MARKDOWN, ignoreCase = true)
        val name = if (isMarkdown) trimmed.dropLast(n = MARKDOWN.length) else trimmed
        return of(title = name)
    }

    private const val MARKDOWN = ".md"
}
