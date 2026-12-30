package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.StringPatterns

internal object TextParts {
    const val PART_CHARS = 5_000

    fun of(text: String, partChars: Int = PART_CHARS): List<String> {
        val paragraphs = text.split(StringPatterns.PARAGRAPH_BREAK).flatMap { paragraph ->
            if (paragraph.length <= partChars) {
                listOf(paragraph)
            } else {
                paragraph.lines().flatMap { it.chunked(partChars) }
            }
        }

        val parts = mutableListOf<StringBuilder>()

        paragraphs.forEach { paragraph ->
            val last = parts.lastOrNull()
            val fits = last != null && last.length + paragraph.length <= partChars

            if (fits) {
                last.append("\n\n").append(paragraph)
            } else {
                parts += StringBuilder(paragraph)
            }
        }

        return parts.map { it.toString() }.filter { it.isNotBlank() }
    }
}
