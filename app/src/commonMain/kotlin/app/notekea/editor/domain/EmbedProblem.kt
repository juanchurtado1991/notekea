package app.notekea.editor.domain

/**
 * Why an embedded note cannot show its text; [CIRCULAR] means it is already shown above in the same chain of embeds,
 * the note itself included.
 */
enum class EmbedProblem {
    MISSING_NOTE,
    UNREADABLE_NOTE,
    MISSING_SECTION,
    CIRCULAR,
    TOO_DEEP;

    companion object {
        /** How many notes deep embeds are shown: a note, the notes it embeds, and theirs. */
        const val MAX_EMBED_DEPTH = 3
    }
}
