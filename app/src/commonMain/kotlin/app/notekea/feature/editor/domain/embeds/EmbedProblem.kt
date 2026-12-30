package app.notekea.feature.editor.domain.embeds

enum class EmbedProblem {
    MISSING_NOTE,
    UNREADABLE_NOTE,
    READ_FAILED,
    MISSING_SECTION,
    CIRCULAR,
    TOO_DEEP;

    companion object {
        const val MAX_EMBED_DEPTH = 3
    }
}
