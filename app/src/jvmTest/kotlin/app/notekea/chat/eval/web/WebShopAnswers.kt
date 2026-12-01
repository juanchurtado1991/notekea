package app.notekea.chat.eval.web

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.eval.AgentResult
import app.notekea.chat.eval.web.WebExamCase.End
import app.notekea.chat.eval.web.WebExamCase.Kind

/**
 * The where-to-buy answers that named no shop of their exam's list, kept for [WebShopJudgeChatModelTest]: a shop the
 * list missed passes when the judge reads, on a page the answer cites, a shop of the person's country selling the
 * thing (the developer, 2026-12-01). A line a task: its vault, its task and its answer, on one line each.
 */
internal object WebShopAnswers {
    fun of(vault: String, cases: List<WebExamCase>, results: List<AgentResult>): String = cases
        .zip(results)
        .filter { (case, result) -> isJudged(case = case, result = result) }
        .joinToString(separator = "") { (case, result) ->
            val answer = (result.steps.last() as AgentStep.Finished).summary

            listOf(vault, case.task, answer)
                .joinToString(separator = "\t") { oneLine(text = it) } + "\n"
        }

    /** The vault, task and answer of each line of [text]. */
    fun read(text: String): List<List<String>> = text
        .lines()
        .filter { it.isNotBlank() }
        .map { line ->
            line.split('\t').map { it.replace(oldValue = NEW_LINE, newValue = "\n") }
        }

    // Only an answer that ended as one and failed for its shops alone.
    private fun isJudged(case: WebExamCase, result: AgentResult): Boolean {
        val isWhereToBuy = case.kind == Kind.WHERE_TO_BUY && case.ends == End.ANSWER
        val isShopsOnly = result.problem?.startsWith(prefix = WebExamGrade.MISSING) == true

        return isWhereToBuy &&
            isShopsOnly &&
            result.steps.last() is AgentStep.Finished
    }

    private fun oneLine(text: String): String = text
        .replace(oldValue = "\t", newValue = " ")
        .replace(oldValue = "\n", newValue = NEW_LINE)

    private const val NEW_LINE = " ⏎ "
}
