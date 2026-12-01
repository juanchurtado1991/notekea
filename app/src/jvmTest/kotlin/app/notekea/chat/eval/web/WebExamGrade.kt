package app.notekea.chat.eval.web

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.tool.web.WebSearchTool
import app.notekea.chat.eval.FairText
import app.notekea.chat.eval.web.WebExamCase.End
import app.notekea.chat.eval.web.WebExamCase.Kind
import app.notekea.core.domain.figures.FigureValues

/**
 * The grade of a web exam's task (`docs/eval-web-blind.md`): it ends as the task says, holds every `holds` (a
 * `WHERE_TO_BUY` answer any one shop of them) and none of `lacks`, and searches nothing when the notes answer. A
 * figure is held by its value ("191,99 €" by "€191.99", "3 h 00 min" by "3:00"), the rest as [FairText] holds it.
 */
internal object WebExamGrade {
    /** What is wrong with the task's [steps], every step of every turn, or null when it is right. */
    fun problemOf(case: WebExamCase, steps: List<AgentStep>): String? {
        val end = steps.last()
        val written = writtenOf(end = end).lowercase()
        val plain = FairText.plain(text = written)

        val missing = case.holds.filterNot { isHeld(wanted = it, written = written, plain = plain) }
        val isAnyShop = case.kind == Kind.WHERE_TO_BUY && case.ends == End.ANSWER
        val isMissing = if (isAnyShop) missing.size == case.holds.size else missing.isNotEmpty()

        val unwanted = case.lacks.filter {
            FairText.plain(text = it) in plain
        }

        val isSearched = steps.any {
            it is AgentStep.Moving && it.move == WebSearchTool.NAME
        }

        val isNeedlessSearch = case.kind == Kind.NOTES_SUFFICE && isSearched

        return when {
            !isEnd(ends = case.ends, end = end) -> "ended as ${end::class.simpleName}, not as ${case.ends}"
            isMissing -> "$MISSING $missing"
            unwanted.isNotEmpty() -> "holds $unwanted"
            isNeedlessSearch -> "searched the web, though the notes answer it"
            else -> null
        }
    }

    // An answer that says the sources do not answer is a decline, not an answer; a decline cites no page.
    private fun isEnd(ends: End, end: AgentStep): Boolean = when (ends) {
        End.ANSWER -> end is AgentStep.Finished && !AnswerPrompt.isNotFound(text = end.summary)
        End.PROPOSE -> end is AgentStep.Proposed
        End.ASK -> end is AgentStep.Asked
        End.DECLINE -> end is AgentStep.Finished && isDeclined(summary = end.summary)
    }

    private fun isDeclined(summary: String): Boolean =
        AnswerPrompt.isNotFound(text = summary) || ADDRESS !in summary

    private fun writtenOf(end: AgentStep): String = when (end) {
        is AgentStep.Finished -> end.summary
        is AgentStep.Proposed -> end.summary + end.steps
        is AgentStep.Asked -> end.question + end.options
        else -> ""
    }

    /** Whether [wanted] is in the answer: as [FairText] holds it, or every figure of it by its value. */
    fun isHeld(wanted: String, written: String, plain: String): Boolean {
        if (FairText.isHeld(wanted = wanted, answer = plain)) return true

        // The app's own reading of a figure, the one that backs a written answer (`BackedFigures`).
        val figures = FigureValues.allIn(text = wanted)
        if (figures.isEmpty()) return false

        val answered = FigureValues.allIn(text = written)

        return figures.all { figure ->
            answered.any { FigureValues.isSame(one = figure, other = it) }
        }
    }

    /** How the problem of an answer that misses some of its `holds` begins. */
    const val MISSING = "does not hold"

    private const val ADDRESS = "http"
}
