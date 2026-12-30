package app.notekea.core.llm.domain

const val ROUTER_PROMPT = "You say how a request"
const val LOOP_PROMPT = "You work on a task in the person's notes"
const val REVIEW_PROMPT = "A person's request changes notes"

fun List<ChatMessage>.isLoopCall(): Boolean = first().text.startsWith(LOOP_PROMPT)

fun FakeLlmEngine.loopTasks(): List<String> = generated
    .filter { it.isLoopCall() }
    .map { it.last().text }
