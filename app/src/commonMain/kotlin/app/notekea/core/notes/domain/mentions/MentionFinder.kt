package app.notekea.core.notes.domain.mentions

/**
 * Whole words in any case, never inside code, a link, a web address or a `#tag`. Ranges are ordered and never overlap.
 */
interface MentionFinder {
    fun find(markdown: String, names: List<String>): List<IntRange>
}
