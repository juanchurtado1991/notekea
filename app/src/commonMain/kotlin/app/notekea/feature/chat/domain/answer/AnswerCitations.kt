package app.notekea.feature.chat.domain.answer

object AnswerCitations {
    private val SPACE_BEFORE_END = Regex("""^[ \t]+(?=[.,;:!?]+(?:\s|$))""")

    fun of(text: String, read: List<AnswerSource>): Answer {
        val marks = CitationMarks.of(text)

        val order = marks
            .map { it.number }
            .filter {
                it in 1..read.size
            }.distinct()

        val firstMark = marks.firstOrNull()?.range?.first ?: text.length
        val cited = StringBuilder(text.substring(0, firstMark))

        marks.forEachIndexed { index, mark ->
            val position = order.indexOf(mark.number)
            cited.trimEndSpaces()
            if (position >= 0) cited.append(" [${position + 1}]")

            val next = marks.getOrNull(index + 1)?.range?.first ?: text.length
            val after = text.substring(mark.range.last + 1, next)
            cited.append(SPACE_BEFORE_END.replace(after, ""))
        }

        return Answer(
            cited.toString().trim(),
            order.mapIndexed { index, excerpt ->
                read[excerpt - 1].copy(index + 1)
            }
        )
    }

    private fun StringBuilder.trimEndSpaces() {
        while (lastOrNull()?.isWhitespace() == true) deleteAt(lastIndex)
    }
}
