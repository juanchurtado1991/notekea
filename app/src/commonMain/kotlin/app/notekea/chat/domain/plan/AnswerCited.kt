package app.notekea.chat.domain.plan

/**
 * Text appended from the chat's last answer cites the pages that answer cited, by the code: "add it to my garden
 * plan" of a web answer of four tips, each with its page, appended the four with no link (suite3 web 5,
 * 2026-12-13). A line the answer backs gets the link of the page that line cited ([PageCited]).
 */
internal object AnswerCited {
    /** [steps] with each appended text cited from [answer]; as they are when it cites no page. */
    fun of(steps: List<PlannedStep>, answer: String?): List<PlannedStep> {
        val pages = pagesOf(answer = answer.orEmpty())
        if (pages.isEmpty()) return steps

        return steps.map { step ->
            val text = step[ActionField.TEXT]
            val isAppended = step.kind == ActionKind.APPEND_TEXT && text != null
            if (!isAppended) return@map step

            val cited = PageCited.of(
                text = text.orEmpty(),
                pages = pages
            )

            step.copy(fields = step.fields + (ActionField.TEXT to cited))
        }
    }

    // Each page [answer] links, with the answer's lines that link it, their links taken out, as its text.
    private fun pagesOf(answer: String): List<ReadPage> {
        val cited = answer.lines().flatMap { line ->
            val said = LINK.replace(input = line, replacement = "")

            LINK
                .findAll(input = line)
                .map { link ->
                    link.groupValues[1] to said
                }
                .toList()
        }

        return cited
            .groupBy(
                keySelector = { it.first },
                valueTransform = { it.second }
            )
            .map { (address, lines) ->
                ReadPage(
                    address = address,
                    text = lines.joinToString(separator = "\n")
                )
            }
    }

    private val LINK = Regex(pattern = "\\[[^\\]]*]\\((https?://[^)\\s]+)\\)")
}
