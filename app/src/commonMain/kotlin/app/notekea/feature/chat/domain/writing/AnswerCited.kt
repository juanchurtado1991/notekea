package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep

internal object AnswerCited {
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

            val cited = PageCited.of(text.orEmpty(), pages)

            val sourced = PageCited.underOf(
                cited,
                pages + read,
                read,
                task
            )

            val linked = if ("http" in sourced) sourced else PageCited.of(sourced, read)

            step.copy(fields = step.fields + (ActionField.TEXT to linked))
        }
    }

    fun inAnswer(answer: String, read: List<ReadPage>, links: WebLinks = WebLinks(read)): String {
        val linked = links.kept(answer).trim()
        if ("http" in linked) return linked
        return PageCited.of(linked, read)
    }

    fun pagesOf(answer: String): List<ReadPage> {
        val cited = answer.lines().flatMap { line ->
            val said = LINK.replace(line, "")

            LINK
                .findAll(input = line)
                .map { link ->
                    link.groupValues[MarkdownPatterns.WEB_ADDRESS_GROUP] to said
                }.toList()
        }

        return cited
            .groupBy(keySelector = { it.first }, valueTransform = { it.second })
            .map { (address, lines) ->
                ReadPage(address, lines.joinToString("\n"))
            }
    }

    private val LINK = MarkdownPatterns.WEB_LINK
}
