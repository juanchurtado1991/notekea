package app.notekea.core.llm.domain

// How the chat's two main prompts start (TurnRouter's and LoopPrompt's), so a fake reply tells its calls apart.
const val ROUTER_PROMPT = "You say how a request"
const val LOOP_PROMPT = "You work on a task in the person's notes"
const val REVIEW_PROMPT = "A person's request changes notes"

fun List<ChatMessage>.isLoopCall(): Boolean = first().text.startsWith(LOOP_PROMPT)

// The task each loop call was given, in order.
fun FakeLlmEngine.loopTasks(): List<String> = generated
    .filter { it.isLoopCall() }
    .map { it.last().text }
