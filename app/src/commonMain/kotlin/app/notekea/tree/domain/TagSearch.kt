package app.notekea.tree.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * Finds tags for the tag picker among the vault's `tags`, already ranked by [TagRanking]: typed
 * text (a leading `#` ignored, letter case too) matches tags that start with it first, then tags that contain it,
 * each group in rank order. [newTag] is the typed text as a tag to create, when it is a valid tag the vault lacks.
 */
class TagSearch {
    fun search(tags: List<String>, query: String, limit: Int): List<String> {
        val typed = MarkdownSyntax.tagNameOf(query.trim()).lowercase()

        if (typed.isEmpty()) return tags.take(limit)

        val (starting, others) = tags
            .filter { it.lowercase().contains(typed) }
            .partition { it.lowercase().startsWith(typed) }

        return (starting + others).take(limit)
    }

    /** [query] as a new tag (spaces become `-`), or null when it is empty, not a valid tag or already in `tags`. */
    fun newTag(tags: List<String>, query: String): String? {
        val name = MarkdownSyntax
            .tagNameOf(written = query.trim())
            .replace(StringPatterns.WHITESPACE, StringPatterns.HYPHEN)

        val isValid = MarkdownSyntax.TAG_NAME.matches(name)

        return name.takeIf {
            isValid && tags.none {
                it.equals(name, true)
            }
        }
    }
}
