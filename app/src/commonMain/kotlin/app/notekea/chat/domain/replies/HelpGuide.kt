package app.notekea.chat.domain.replies

import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.TextFolder

/**
 * The app's guide (`files/guide/guide.md`) as [HelpTopic]s: one per `# ` heading, with its `words:` and `try:`
 * lines; the topics a question is about are those whose title and words share the most with it.
 */
class HelpGuide(val topics: List<HelpTopic>) {
    /** Up to [max] topics about [question], the closest first; none when nothing matches. */
    fun about(question: String, max: Int = MAX_TOPICS): List<HelpTopic> {
        val asked = plain(question)

        return topics
            .map { topic ->
                topic to (topic.words + topic.title).sumOf { phrase ->
                    val words = plain(phrase)
                    if (words.isNotBlank() && words in asked) words.length else 0
                }
            }.filter { (_, score) -> score > 0 }
            .sortedByDescending { (_, score) -> score }
            .take(n = max)
            .map { (topic, _) -> topic }
    }

    companion object {
        private const val MAX_TOPICS = 3
        private const val WORDS = "words:"
        private const val TRY = "try:"
        private val SHORTCUT = Regex("\\{([a-zA-Z]+)\\}")
        private val COMMENT = Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL)

        /** The guide in [markdown]: everything before the first `# ` heading is left out. */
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

        /** [text] with every `{name}` written as [shortcuts] has it; a name it lacks stays as it was. */
        fun filled(
            text: String,
            shortcuts: Map<String, String>
        ): String = SHORTCUT.replace(text) { match ->
            shortcuts[match.groupValues[1]] ?: match.value
        }

        /** The `{name}`s [text] uses, so a test can check every one is known. */
        fun shortcutsIn(text: String): Set<String> = SHORTCUT
            .findAll(input = text)
            .map {
                it.groupValues[1]
            }.toSet()

        private fun topicOf(block: String): HelpTopic {
            val lines = block.lines()
            val rest = lines.drop(1)

            val words = rest
                .firstOrNull { it.startsWith(WORDS) }
                ?.removePrefix(prefix = WORDS)
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                .orEmpty()

            val tryRequest = rest
                .firstOrNull { it.startsWith(TRY) }
                ?.removePrefix(prefix = TRY)
                ?.trim()

            val text = rest
                .filterNot {
                    it.startsWith(WORDS) || it.startsWith(TRY)
                }.joinToString("\n")
                .trim()

            return HelpTopic(
                lines.first().trim(),
                words,
                tryRequest = tryRequest,
                text = text
            )
        }

        private fun plain(text: String): String = TextFolder
            .fold(text = text)
            .replace(Regex("[¿?¡!.,:;\"']"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .let { " $it " }
    }
}
