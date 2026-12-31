package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.answer.AnswerSource
import app.notekea.feature.chat.domain.language.ReplyLines
import app.notekea.feature.chat.domain.writing.NoteDraft
import app.notekea.feature.chat.presentation.model.ChatAction
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatState

internal class ChatTranscript(private val replyLines: ReplyLines) {
    suspend fun of(state: ChatState): String = buildString {
        appendLine("# Notekea chat")
        appendLine()

        val model = state.tier?.name?.lowercase() ?: "unknown"

        appendLine("Model: $model")

        state.entries.forEach { entry ->
            appendLine()
            appendLine("## ${entry.question}")
            appendLine()
            appendLine("Scope: ${entry.scope.name.lowercase()}${entry.scopeName?.let { " ($it)" }.orEmpty()}")
            appendLine("Outcome: ${entry.outcome?.name?.lowercase() ?: "answering"}")
            entry.error?.let { appendLine("Error: $it") }
            entry.moves.forEach { appendLine("Step: ${it.move} ${it.target}") }

            if (entry.answer.isNotBlank()) {
                appendLine()
                appendLine(entry.answer)
            }

            if (entry.unbacked.isNotEmpty()) {
                appendLine()
                appendLine(UNBACKED + entry.unbacked.joinToString())
            }

            if (entry.assumed.isNotEmpty()) {
                appendLine()
                appendLine(ASSUMED + entry.assumed.joinToString())
            }

            if (entry.isCut) {
                appendLine()
                appendLine(CUT)
            }

            if (entry.readInPart.isNotEmpty()) {
                appendLine()
                appendLine(READ_IN_PART + entry.readInPart.joinToString())
            }

            if (entry.outcome == TurnOutcome.NOT_FOUND) {
                appendLine()
                appendLine(SHOWN + replyLines.notFound(entry.language))
            }

            if (entry.isPersonWithheld) {
                appendLine(SHOWN + replyLines.personWithheld(entry.language))
            }

            entry.webProblem?.let { appendLine(SHOWN + replyLines.webProblem(it, entry.language)) }

            sources(entry.sources)
            entry.pages.forEach { appendLine("Page: ${it.title} ${it.address}") }
            entry.action?.let { action(it) }
            offers(entry)
        }
    }

    private fun StringBuilder.offers(entry: ChatEntry) {
        val isAnswered = entry.outcome == TurnOutcome.ANSWERED

        val offers = listOfNotNull(
            "search the web".takeIf { entry.canSearchWeb },
            "keep what the web said as a note".takeIf {
                entry.isSaveOffered && isAnswered
            },
            entry.offered?.let { "try \"$it\"" }
        ) + entry.options.map { "\"$it\"" }

        if (offers.isEmpty()) return

        appendLine()
        appendLine("Offered: ${offers.joinToString("; ")}")
    }

    private fun StringBuilder.sources(sources: List<AnswerSource>) {
        if (sources.isEmpty()) return

        appendLine()
        appendLine("Sources:")

        sources.forEach { source ->
            val place = (listOf(source.note.value) + source.headingPath.drop(1))
                .joinToString(" › ")

            val snippet = source
                .text
                .replace(oldChar = '\n', newChar = ' ')
                .take(SNIPPET_CHARS)

            appendLine("[${source.number}] $place: $snippet")
        }
    }

    private fun StringBuilder.action(action: ChatAction) {
        appendLine()
        appendLine("Action: ${action.status.name.lowercase()}")

        (action.leftOut + listOfNotNull(action.problem)).forEach { problem ->
            val said = if (problem is ActionProblem.NotCarried) REPLACED + stepOf(problem.step) else "Problem: $problem"
            appendLine(said)
        }

        (action.shown + action.steps).forEach { appendLine("- ${stepOf(it)}") }

        action.found.forEach { found ->
            appendLine("Found ${found.rows.size}${found.query?.let { " with $it" }.orEmpty()}:")

            found.rows.forEach { row ->
                appendLine("  - ${row.note.value} ${row.cells.joinToString(" · ")}")
            }
        }

        action.done?.let {
            appendLine("Done: created ${it.created}, changed ${it.changed}, moved ${it.moved}")
        }
    }

    private fun stepOf(step: ActionStep): String = listOfNotNull(
        step.kind.written,
        step
            .notes
            .takeIf { it.isNotEmpty() }
            ?.joinToString { it.value },
        step.folder?.value?.let { "folder=$it" },
        step.target?.value?.let { "target=$it" },
        step.title?.let { "title=$it" },
        step.property?.let { "$it=${step.value}" },
        step.tag?.let { "#$it" },
        step.text?.let { text ->
            "text=" + text.replace("\n", "\n    ")
        },
        step.due?.let { "due=$it" },
        step
            .content
            .takeIf { it.isNotEmpty() }
            ?.joinToString(separator = "\n") { draft -> writtenOf(draft, step) }
    ).joinToString(" ")

    private fun writtenOf(draft: NoteDraft, step: ActionStep): String {
        val isShown =
            draft.text.isBlank() ||
                draft.text == step.text ||
                step.kind == ActionKind.CREATE_CHART

        if (isShown) return "writes ${draft.path.value}"

        val indented = draft.text.trimEnd().replace("\n", "\n    ")

        return "writes ${draft.path.value}:\n    $indented"
    }

    private companion object {
        const val SNIPPET_CHARS = 200
        const val SHOWN = "Shown: "
        const val REPLACED = "Only on the card replaced: "
        const val CUT = "Cut here: no room left for the rest of the answer."
        const val READ_IN_PART = "Read only in part: "
        const val UNBACKED = "Figures nothing backs: "
        const val ASSUMED = "Figures read one of two ways: "
    }
}
