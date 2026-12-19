package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.chat.presentation.model.ChatAction
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatState

/**
 * The chat as Markdown for Copy chat: every question, how it ended, the answer, the passages it read and what an
 * action planned and did and the buttons left under it, so a wrong answer can be reported with all it was given. A
 * report, in English like the crash report, not the chat's own words.
 */
internal object ChatTranscript {
    private const val SNIPPET_CHARS = 200

    // The line the chat shows for a turn not found, in its reply's language (chat_not_found, chat_not_found_es):
    // without it a turn that showed it was read as silent.
    private const val NOT_FOUND_SHOWN = "Shown: I couldn't find this in your notes."
    private const val NOT_FOUND_SHOWN_ES = "Shown: No encontré esto en tus notas."

    // The line shown when the web asked for was a private person's (chat_person_withheld, chat_person_withheld_es).
    private const val PERSON_SHOWN = "Shown: I don't look up private people on the web."
    private const val PERSON_SHOWN_ES = "Shown: No busco a personas particulares en internet."

    fun of(state: ChatState): String = buildString {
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

            if (entry.outcome == TurnOutcome.NOT_FOUND) {
                val isSpanish = entry.language == ReplyLanguage.SPANISH
                appendLine()
                appendLine(if (isSpanish) NOT_FOUND_SHOWN_ES else NOT_FOUND_SHOWN)
            }

            if (entry.isPersonWithheld) {
                val isSpanish = entry.language == ReplyLanguage.SPANISH
                appendLine(if (isSpanish) PERSON_SHOWN_ES else PERSON_SHOWN)
            }

            sources(sources = entry.sources)
            entry.pages.forEach { appendLine("Page: ${it.title} ${it.address}") }
            entry.action?.let { action(action = it) }
            offers(entry = entry)
        }
    }

    // The buttons the turn left under its answer: what the person could press next.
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
        appendLine("Offered: ${offers.joinToString(separator = "; ")}")
    }

    private fun StringBuilder.sources(sources: List<AnswerSource>) {
        if (sources.isEmpty()) return

        appendLine()
        appendLine("Sources:")

        sources.forEach { source ->
            val place = (listOf(source.note.value) + source.headingPath.drop(n = 1))
                .joinToString(separator = " › ")

            val snippet = source
                .text
                .replace(oldChar = '\n', newChar = ' ')
                .take(n = SNIPPET_CHARS)

            appendLine("[${source.number}] $place: $snippet")
        }
    }

    private fun StringBuilder.action(action: ChatAction) {
        appendLine()
        appendLine("Action: ${action.status.name.lowercase()}")
        action.problem?.let { appendLine("Problem: $it") }

        (action.shown + action.steps).forEach { appendLine("- ${stepOf(step = it)}") }

        action.found.forEach { found ->
            appendLine("Found ${found.rows.size}${found.query?.let { " with $it" }.orEmpty()}:")

            found.rows.forEach { row ->
                appendLine("  - ${row.note.value} ${row.cells.joinToString(separator = " · ")}")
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
        step.period?.let { "period=$it" },
        // Whole, its lines indented under the step: the text is what the card proposes to write, and cut it hid half
        // the cards (suite3 16, 2026-12-12).
        step.text?.let { text ->
            "text=" + text.replace(oldValue = "\n", newValue = "\n    ")
        },
        step.due?.let { "due=$it" },
        step
            .content
            .takeIf { it.isNotEmpty() }
            ?.joinToString(separator = "\n") { draft -> writtenOf(draft = draft, step = step) }
    ).joinToString(separator = " ")

    // A new note's text, whole and indented, unless the step's text already wrote it: "writes Focus.md" alone hid
    // what the card proposes to write (a fresh batch, 2026-12-13).
    private fun writtenOf(draft: NoteDraft, step: ActionStep): String {
        // A chart's file is its script, written above as its text.
        val isShown =
            draft.text.isBlank() ||
                draft.text == step.text ||
                step.kind == ActionKind.CREATE_CHART

        if (isShown) return "writes ${draft.path.value}"

        val indented = draft.text.trimEnd().replace(oldValue = "\n", newValue = "\n    ")

        return "writes ${draft.path.value}:\n    $indented"
    }
}
