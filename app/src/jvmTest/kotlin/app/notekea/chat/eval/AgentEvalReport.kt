package app.notekea.chat.eval

import app.notekea.core.llm.domain.ModelSize
import app.notekea.feature.chat.domain.turn.AgentStep

/** The report of one evaluation set (`build/reports/<set>-<size>.md`): the share right, and each task's calls. */
internal class AgentEvalReport(
    private val trace: EvalTrace,
    private val size: ModelSize
) {
    fun of(vault: String, results: List<AgentResult>, right: Int): String = buildString {
        val moves = results.map {
            it.steps.count { step ->
                step is AgentStep.Moving
            }
        }

        append("# Agent mode on $vault (${size.id})\n\n")
        append("$right of ${results.size} right (${right * PERCENT / results.size} %), ")
        append("moves ${moves.average().toInt()} on average (${moves.max()} at most), ")
        val seconds = results.map { it.seconds }

        append("${seconds.average().toInt()} s a task on average (${seconds.max()} s at most)\n")

        val categories = results.mapNotNull { result ->
            result.problem?.let {
                EvalTraceReport.categoryOf(
                    it,
                    result.steps.last(),
                    result.callsOf(trace)
                )
            }
        }

        append(EvalTraceReport.summary(categories))
        append("\n${reliabilityOf(results)}\n")

        results.forEach { result ->
            val calls = result.callsOf(trace)

            append("\n## ${if (result.problem == null) "✓" else "✗"} ${result.case.task}\n\n")

            EvalTraceReport.routeOf(calls)?.let { append("Routed to $it.\n\n") }

            trace
                .frameOf(result.case.task)
                ?.let { append("Frame: ${EvalTraceReport.frameOf(it)}.\n\n") }

            result.steps.forEach { append("- ${shown(it)}\n") }

            result.problem?.let {
                append(
                    failed(result, it)
                )
            }

            append("\n${result.seconds} s\n")
        }
    }

    // What the model read for each task: every prompt it was given, the excerpts and pages among them.
    private fun reliabilityOf(results: List<AgentResult>): String {
        val tasks = results.map { result ->
            Reliability.Task(
                result.case.traits,
                result.steps.last(),
                result.callsOf(trace = trace).map { it.prompt },
                result.problem == null
            )
        }

        return "${Reliability.lineOf(tasks)}\n\n${Reliability.failuresOf(tasks)}"
    }

    private fun shown(step: AgentStep): String = when (step) {
        is AgentStep.Moving -> "${step.move} ${step.target}"
        else -> step.toString().take(STEP_CHARS)
    }

    // What went wrong, with what the agent had found by its last move.
    private fun failed(result: AgentResult, problem: String): String = buildString {
        val calls = result.callsOf(trace)
        val category = EvalTraceReport.categoryOf(problem, result.steps.last(), calls)

        append("\n**$problem**\n\nKind: $category.\n")

        trace.lastPrompt(result.asked.last())?.let { prompt ->
            append("\n<details><summary>Found by the last move</summary>\n\n```\n")
            append(prompt.substringAfter(delimiter = "so far:\n").take(PROMPT_CHARS))
            append("\n```\n</details>\n")
        }

        append(EvalTraceReport.traced(calls))
    }

    private companion object {
        const val PERCENT = 100
        const val PROMPT_CHARS = 4_000
        const val STEP_CHARS = 600
    }
}
