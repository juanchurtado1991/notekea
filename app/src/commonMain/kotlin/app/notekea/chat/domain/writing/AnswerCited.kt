package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep

/**
 * Text appended from the web cites its pages, by the code: four tips of a web answer were appended with no link
 * (suite3 web 5, 2026-12-13). A line the last answer backs gets the link of the page that line cited ([PageCited]);
 * with no line linked, the page that backs the whole text is linked under it.
 */
internal object AnswerCited {
    /** [steps] with each text appended cited from [answer] and the pages [read] for [task], or as they are. */
    fun of(
        steps: List<PlannedStep>,
        answer: String?,
        read: List<ReadPage> = emptyList(),
        task: String = ""
    ): List<PlannedStep> {
        val pages = pagesOf(answer = answer.orEmpty())
        val isFromWeb = pages.isNotEmpty() || read.isNotEmpty()
        if (!isFromWeb) return steps

        return steps.map { step ->
            val text = step[ActionField.TEXT]
            val isAppended = step.kind == ActionKind.APPEND_TEXT && text != null
            if (!isAppended) return@map step

            val cited = PageCited.of(
                text = text.orEmpty(),
                pages = pages
            )

            val sourced = PageCited.underOf(
                text = cited,
                pages = pages + read,
                read = read,
                task = task
            )

            // Still with no link, each line is of the page read that backs it: tips copied from a page read again had
            // none, as the answer said them in other words (suite3 web 5, 2026-12-16).
            val linked =
                if ("http" in sourced) sourced else PageCited.of(text = sourced, pages = read)

            step.copy(fields = step.fields + (ActionField.TEXT to linked))
        }
    }

    /**
     * An answer from the pages [read], its links set to their addresses as they are ("…/melting-point_of_gold" led
     * nowhere, practice web 6, 2026-12-15); with no link at all, the page that backs each line linked after it.
     */
    fun inAnswer(answer: String, read: List<ReadPage>): String {
        val linked = PageLinks.kept(text = answer, pages = read)
        if ("http" in linked) return linked
        return PageCited.of(text = linked, pages = read)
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
