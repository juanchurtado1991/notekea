package app.notekea.chat.eval

import app.notekea.chat.domain.agent.AgentStep

/**
 * One task of an evaluation set as it ran: its steps, how long it took, and what was wrong (null: right); [asked] is
 * what the person asked in each turn, the task alone unless they went on ("Busca en internet: …").
 */
internal class AgentResult(
    val case: AgentEvalCase,
    val steps: List<AgentStep>,
    val seconds: Long,
    val problem: String?,
    val asked: List<String> = listOf(case.task)
) {
    /** Every call of every turn, as the trace keeps them by what each turn asked. */
    fun callsOf(trace: EvalTrace): List<TracedCall> = asked.distinct().flatMap {
        trace.of(task = it)
    }
}
