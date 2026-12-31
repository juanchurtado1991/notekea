package app.notekea.feature.chat.domain.tools.lookup

import app.notekea.core.common.StringPatterns
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.tools.CutList
import app.notekea.feature.chat.domain.tools.reading.TextOutline

internal object LongNote {
    fun restOf(text: String, task: String, shown: Int): String {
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

        val written = writingOf(text.drop(shown), task)

        val found = written
            .takeIf { it.isNotEmpty() }
            ?.joinToString(
                separator = "\n",
                prefix = "\nFrom the rest, the paragraphs that write the task's words:\n"
            ) { "- $it" }
            .orEmpty()

        return "$headings$found\nWhat the note says is in all of it, not only in its first part."
    }

    private fun writingOf(rest: String, task: String): List<String> {
        val words = TextFolder.WORD
            .findAll(task.lowercase())
            .map { it.value }
            .filter { it.length >= MIN_WORD }
            .map { it.removeSuffix("s") }
            .distinct()
            .toList()

        val paragraphs = rest
            .split(StringPatterns.PARAGRAPH_BREAK)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val written = paragraphs.map { paragraph ->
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
            val paragraph = paragraphs[index].take(PARAGRAPH_CHARS)
            left -= paragraph.length
            paragraph.takeIf { left >= 0 }
        }
    }

    private const val HEADINGS = 40
    private const val PARAGRAPHS = 5
    private const val PARAGRAPH_CHARS = 700
    private const val CHARS = 2_000
    private const val MIN_WORD = 4
}
