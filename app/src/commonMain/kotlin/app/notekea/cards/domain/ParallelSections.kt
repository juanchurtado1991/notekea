package app.notekea.cards.domain

import app.notekea.core.domain.markdown.InlineMarks
import app.notekea.core.domain.markdown.LineMarks

/**
 * The sections that tell the same kind of fact as a sibling, each about its own thing ("## Toledo 14" and "## Delicias
 * 40", both with "Rent:"): a card of their lines names the section; "## Ingredients" beside "## Steps" may be left out.
 */
internal object ParallelSections {
    // The headings, outermost first, of every section among the lines read (headings and text) sharing a label.
    fun of(read: List<Pair<List<String>, String>>): Set<List<String>> {
        val labelled = read.mapNotNull { (headings, line) ->
            val label = InlineMarks
                .labelOf(text = LineMarks.of(line = line).text)
                ?.trim()
                ?.lowercase()

            label?.takeIf { headings.isNotEmpty() }?.let {
                headings to it
            }
        }

        val sections = labelled.groupBy(
            keySelector = { it.first },
            valueTransform = { it.second }
        ).mapValues { it.value.toSet() }

        return sections.keys.filterTo(destination = HashSet()) { section ->
            sections.any { (other, labels) ->
                other != section &&
                    other.dropLast(n = 1) == section.dropLast(n = 1) &&
                    labels.any { it in sections.getValue(section) }
            }
        }
    }
}
