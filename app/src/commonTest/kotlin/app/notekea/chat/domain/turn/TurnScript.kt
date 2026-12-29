package app.notekea.chat.domain.turn

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.REVIEW_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT

/** Has the model route a turn to [work], make its [calls] one by one and mark the reviewed notes with [marks]. */
fun FakeLlmEngine.scriptTurn(
    vararg calls: String,
    work: String = "ask",
    skill: String = "none",
    marks: String = ""
) {
    val left = ArrayDeque(calls.toList())
    val route = RouteReply.of(work, skill)

    reply = { messages ->
        val asked = messages.first().text

        when {
            asked.startsWith(ROUTER_PROMPT) -> route
            asked.startsWith(LOOP_PROMPT) -> left.removeFirst()
            asked.startsWith(REVIEW_PROMPT) -> marks
            asked.startsWith(RouteReply.PERSON_ASKED) -> RouteReply.NO_PERSON
            else -> "The rent is **11,400 euros** a year."
        }
    }
}
