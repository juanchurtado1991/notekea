package app.notekea.core.common.markdown

import app.notekea.core.common.StringPatterns

data class ListLine(
    val prefix: String,
    val marker: String,
    val content: String,
    val delimiter: String,
    val number: Int?
) {
    val isItem: Boolean get() = marker.isNotEmpty()

    val isTask: Boolean get() = marker.contains(MarkdownSyntax.TASK_BOX_OPEN)

    val isQuote: Boolean get() = MarkdownSyntax.QUOTE_MARK in prefix

    val quote: String
        get() {
            val end = prefix.lastIndexOf(char = MarkdownSyntax.QUOTE_MARK) + 1
            if (end == 0) return StringPatterns.EMPTY

            val hasSpace = prefix.getOrNull(index = end)?.let { StringPatterns.isIndent(it) } == true

            return prefix.substring(0, if (hasSpace) end + 1 else end)
        }

    val indent: Int get() = prefix.length - quote.length

    val textOffset: Int get() = if (isTask) {
        MarkdownSyntax.BULLET.length
    } else {
        marker.length
    }

    fun nextMarker(): String = when {
        number != null -> {
            (number + 1).toString() + delimiter + StringPatterns.SPACE
        }

        isTask -> {
            marker.first() +
                StringPatterns.SPACE +
                MarkdownSyntax.TASK_BOX
        }

        else -> {
            marker
        }
    }

    companion object {
        // `[\s\S]` and `\z`: a line can hold U+2028, U+0085 or a lone `\r`, which `.` and `$` treat as line ends.
        private val LINE = Regex(
            "^(${MarkdownSyntax.QUOTE_PREFIX_PATTERN})" +
                "([-*+][ \\t]\\[[ xX]][ \\t]|[-*+][ \\t]|(\\d{1,9})([.)])[ \\t])?([\\s\\S]*)\\z"
        )

        fun of(line: String): ListLine {
            val groups = LINE.find(line)?.groupValues.orEmpty()

            return ListLine(
                groups.getOrElse(1) { StringPatterns.EMPTY },
                groups.getOrElse(2) { StringPatterns.EMPTY },
                groups.getOrElse(5) { line },
                groups.getOrElse(4) { StringPatterns.EMPTY },
                groups.getOrNull(3)?.toIntOrNull()
            )
        }
    }
}
