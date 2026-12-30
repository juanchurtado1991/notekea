package app.notekea.feature.chat.domain.context

import app.notekea.core.common.StringPatterns

object StepChunks {
    fun of(entry: String): List<String> {
        val lines = entry.trim().lines()
        val first = lines.firstOrNull().orEmpty()

        val paragraphs = lines
            .drop(n = 1)
            .joinToString(separator = "\n")
            .split(StringPatterns.PARAGRAPH_BREAK)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .flatMap { it.chunked(MOST_CHARS) }

        val joined = paragraphs.fold(emptyList<String>()) { parts, paragraph ->
            val last = parts.lastOrNull()
            val isJoined = last != null && last.length + paragraph.length < MOST_CHARS
            if (isJoined) parts.dropLast(n = 1) + "$last\n\n$paragraph" else parts + paragraph
        }

        return listOf(first) + joined
    }

    fun headingOf(entry: String): String = entry
        .trim()
        .lineSequence()
        .firstOrNull()
        .orEmpty()
        .take(MOST_HEADING)

    const val MOST_CHARS = 700
    private const val MOST_HEADING = 120
}
