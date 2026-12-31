package app.notekea.feature.chat.domain.tools.lookup

import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.tools.CutList
import app.notekea.feature.chat.domain.tools.GivenText
import app.notekea.feature.chat.domain.tools.reading.TextOutline

internal object LongNote {
    class Rest(val said: String, val given: List<IntRange>)

    fun restOf(text: String, task: String, shown: Int): Rest {
        val named = TextOutline.of(text = text).filter { it.level > 0 }

        val cut = named.lastOrNull {
            it.start < shown && it.end > shown
        }

        val parts = listOfNotNull(cut) + named.filter { it.start >= shown }

        val headings = CutList
            .inLine(parts.map { it.heading }, HEADINGS)
            .takeIf { it.isNotEmpty() }
            ?.let { "\nThe rest is under these headings: $it. Read one whole with section." }
            .orEmpty()

        val given = writingOf(text, task, shown)

        val found = given
            .takeIf { it.isNotEmpty() }
            ?.joinToString(
                separator = "\n",
                prefix = "\nFrom the rest, the paragraphs that write the task's words:\n"
            ) { "- ${text.substring(it)}" }
            .orEmpty()

        return Rest("$headings$found\nWhat the note says is in all of it, not only in its first part.", given)
    }

    private fun writingOf(text: String, task: String, shown: Int): List<IntRange> {
        val words = TextFolder.WORD
            .findAll(task.lowercase())
            .map { it.value }
            .filter { it.length >= MIN_WORD }
            .map { it.removeSuffix("s") }
            .distinct()
            .toList()

        val places = GivenText.placesOf(text, listOf(text.drop(shown)), shown).flatten()

        val written = places.map { place ->
            val paragraph = text.substring(place)
            val lowered = paragraph.lowercase()
            val folded = TextFolder.fold(paragraph)

            words.filter {
                it in lowered || it in folded
            }
        }

        val best = RarestWords
            .rankedOf(written)
            .take(n = PARAGRAPHS)
            .sorted()

        var left = CHARS

        return best.mapNotNull { index ->
            val place = places[index]
            val given = place.first..minOf(place.last, place.first + PARAGRAPH_CHARS - 1)
            left -= given.count()
            given.takeIf { left >= 0 }
        }
    }

    private const val HEADINGS = 40
    private const val PARAGRAPHS = 5
    private const val PARAGRAPH_CHARS = 700
    private const val CHARS = 2_000
    private const val MIN_WORD = 4
}
