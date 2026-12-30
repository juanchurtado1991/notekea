package app.notekea.feature.chat.domain.replies

import app.notekea.core.common.markdown.LineMarks

class HelpGuide(val topics: List<HelpTopic>) {
    companion object {
        private const val TRY = "try:"
        private val SHORTCUT = Regex("\\{([a-zA-Z]+)\\}")
        private val COMMENT = Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL)

        fun of(markdown: String): HelpGuide {
            val blocks = mutableListOf<MutableList<String>>()

            COMMENT
                .replace(input = markdown, replacement = "")
                .lines()
                .forEach { line ->
                    val marks = LineMarks.of(line)
                    val isTopic = marks.headingLevel == 1 && marks.blockStart == 0

                    if (isTopic) {
                        blocks += mutableListOf(marks.headingTitle)
                    } else {
                        blocks.lastOrNull()?.add(line)
                    }
                }

            return HelpGuide(
                blocks
                    .map { it.joinToString("\n").trim() }
                    .filter { it.isNotEmpty() }
                    .map { topicOf(it) }
            )
        }

        /** A name without a shortcut stays as written. */
        fun filled(text: String, shortcuts: Map<String, String>): String = SHORTCUT.replace(text) { match ->
            shortcuts[match.groupValues[1]] ?: match.value
        }

        private fun topicOf(block: String): HelpTopic {
            val lines = block.lines()
            val rest = lines.drop(1)

            val tryRequest = rest
                .firstOrNull { it.startsWith(TRY) }
                ?.removePrefix(prefix = TRY)
                ?.trim()

            val text = rest
                .filterNot { it.startsWith(TRY) }
                .joinToString("\n")
                .trim()

            return HelpTopic(
                lines.first().trim(),
                tryRequest = tryRequest,
                text = text
            )
        }
    }
}
