package app.notekea.cards.domain

/**
 * The sections of a note that tell the same kind of fact as a sibling section, each about its own thing: "## Toledo
 * 14" and "## Delicias 40" under "# Flats", both with a "Rent:" line. Such a section's title is what tells its facts
 * apart, so a card of one of its lines names it; "## Ingredients" beside "## Steps" names an aspect of the arepas and
 * may be left out (the review of 2026-12-11). Told by the code from the labels the lines write, never by the model.
 */
internal object ParallelSections {
    /** The headings, outermost first, of every section among [read] (each line's headings and its text) that shares a label with a sibling. */
    fun of(read: List<Pair<List<String>, String>>): Set<List<String>> {
        val labelled = read.mapNotNull { (headings, line) ->
            val label = LABEL
                .find(input = line)
                ?.groupValues
                ?.get(index = 1)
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

    // A line's label, after its quote, list or table mark: "Rent: 870 €", "- **Rooms:** 3"; a few words at most.
    private val LABEL =
        Regex(pattern = "^\\s*(?:>\\s*)*(?:(?:[-*+]|\\d+[.)]|\\|)\\s+)?[*_]*([^:*_|]{1,40}?)[*_]*:[*_]*\\s+\\S")
}
