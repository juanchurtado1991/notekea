package app.notekea.core.notes.data

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.WebAddress
import app.notekea.core.notes.domain.mentions.MentionFinder
import app.notekea.core.platform.ComposedPlaces
import app.notekea.core.platform.composed

/**
 * Each name as a whole word in any case and however its accents are written, outside code, links, embeds and web addresses. When names overlap, the longer
 * wins.
 */
class JetBrainsMarkdownMentionFinder : MentionFinder {
    private val codeRanges = MarkdownCodeRanges()

    override fun find(markdown: String, names: List<String>): List<IntRange> {
        val composed = ComposedPlaces(markdown)
        return placesIn(composed.text, names.map { it.composed() }).map { composed.placeOf(it) }
    }

    private fun placesIn(markdown: String, names: List<String>): List<IntRange> {
        val found = names.filter { it.isNotBlank() }.flatMap { name ->
            MarkdownSyntax
                .wordsAlone(words = name.trim())
                .findAll(input = markdown)
                .map { it.range }
                .toList()
        }

        if (found.isEmpty()) return emptyList()

        val excluded = codeRanges.of(markdown = markdown) +
            EXCLUDED.flatMap { pattern ->
                pattern
                    .findAll(input = markdown)
                    .map { it.range }
                    .toList()
            }

        val kept = found.filterNot { place ->
            excluded.any {
                place.first in it || place.last in it
            }
        }

        return kept
            .sortedWith(compareBy<IntRange> { it.first }.thenByDescending { it.last })
            .fold(emptyList()) { taken, place ->
                if (taken.lastOrNull()?.let { place.first <= it.last } == true) {
                    taken
                } else {
                    taken + listOf(place)
                }
            }
    }

    private companion object {
        val EXCLUDED = listOf(
            // [[wiki links]] and ![[embeds]], with their headings, blocks and aliases.
            MarkdownPatterns.WIKI_LINK,
            // [text](address) and ![image](address), whatever the address.
            MarkdownPatterns.MARKDOWN_LINK,
            // Autolinks, <https://x.com> and <a@b.c>, and web addresses written alone, of any scheme.
            WebAddress.BRACKETED_ANY,
            Regex("""\b[a-zA-Z][a-zA-Z0-9+.-]*://[^\s>)]+""")
        )
    }
}
