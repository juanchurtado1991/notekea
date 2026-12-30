package app.notekea.feature.cards.domain.studied

import app.notekea.core.common.markdown.InlineMarks
import app.notekea.core.common.markdown.LineMarks

internal object ParallelSections {
    fun of(read: List<Pair<List<String>, String>>): Set<List<String>> {
        val labelled = read.mapNotNull { (headings, line) ->
            val label = InlineMarks
                .labelOf(LineMarks.of(line).text)
                ?.trim()
                ?.lowercase()

            label?.takeIf { headings.isNotEmpty() }?.let {
                headings to it
            }
        }

        val sections = labelled
            .groupBy(keySelector = { it.first }, valueTransform = { it.second })
            .mapValues { it.value.toSet() }

        return sections.keys.filterTo(HashSet()) { section ->
            sections.any { (other, labels) ->
                other != section &&
                    other.dropLast(n = 1) == section.dropLast(1) &&
                    labels.any { it in sections.getValue(section) }
            }
        }
    }
}
