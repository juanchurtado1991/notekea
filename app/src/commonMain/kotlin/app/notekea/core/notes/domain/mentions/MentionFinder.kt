package app.notekea.core.notes.domain.mentions

interface MentionFinder {
    fun find(markdown: String, names: List<String>): List<IntRange>
}
