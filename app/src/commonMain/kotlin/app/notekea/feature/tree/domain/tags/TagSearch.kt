package app.notekea.feature.tree.domain.tags

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.markdown.MarkdownSyntax

class TagSearch {
    fun search(tags: List<String>, query: String, limit: Int): List<String> {
        val typed = MarkdownSyntax.tagNameOf(query.trim()).lowercase()

        if (typed.isEmpty()) return tags.take(limit)

        val (starting, others) = tags
            .filter { it.lowercase().contains(typed) }
            .partition { it.lowercase().startsWith(typed) }

        return (starting + others).take(limit)
    }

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
