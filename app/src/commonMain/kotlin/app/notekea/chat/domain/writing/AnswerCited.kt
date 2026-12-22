package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.core.domain.markdown.MarkdownPatterns

/**
 * Text appended from the web cites its pages, by the code, never left to the model. A line the last answer backs gets
 * the link of the page that line cited ([PageCited]); with no line linked, the page that backs the whole text is
 * linked under it.
 */
internal object AnswerCited {
    /** [steps] with each text appended cited from [answer] and the pages [read] for [task], or as they are. */
    fun of(
        steps: List<PlannedStep>,
        answer: String?,
        read: List<ReadPage> = emptyList(),
        task: String = ""
    ): List<PlannedStep> {
        val pages = pagesOf(answer.orEmpty())
        val isFromWeb = pages.isNotEmpty() || read.isNotEmpty()
        if (!isFromWeb) return steps

        return steps.map { step ->
            val text = step[ActionField.TEXT]
            val isAppended = step.kind == ActionKind.APPEND_TEXT && text != null
            if (!isAppended) return@map step

            val cited = PageCited.of(
                text.orEmpty(),
                pages
            )

            val sourced = PageCited.underOf(
                cited,
                pages + read,
                read,
                task
            )

            // Still with no link, each line is of the page read that backs it: the answer may say a page's lines in
            // other words.
            val linked = if ("http" in sourced) sourced else PageCited.of(sourced, read)

            step.copy(fields = step.fields + (ActionField.TEXT to linked))
        }
    }

    /**
     * An answer from the pages [read], its links set to their addresses as they are, as a retyped one leads nowhere;
     * with no link at all, the page that backs each line linked after it.
     */
    fun inAnswer(answer: String, read: List<ReadPage>): String {
        val linked = PageLinks.kept(answer, read)
        if ("http" in linked) return linked
        return PageCited.of(linked, read)
    }

    // Each page [answer] links, with the answer's lines that link it, their links taken out, as its text.
    private fun pagesOf(answer: String): List<ReadPage> {
        val cited = answer.lines().flatMap { line ->
            val said = LINK.replace(line, "")

            LINK
                .findAll(input = line)
                .map { link ->
                    link.groupValues[MarkdownPatterns.WEB_ADDRESS_GROUP] to said
                }.toList()
        }

        return cited
            .groupBy(
                keySelector = { it.first },
                valueTransform = { it.second }
            ).map { (address, lines) ->
                ReadPage(
                    address,
                    lines.joinToString("\n")
                )
            }
    }

    private val LINK = MarkdownPatterns.WEB_LINK
}
