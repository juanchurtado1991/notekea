package app.notekea.chat.domain.loop.route

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/**
 * Requests already routed, shown to the router before the person's: a small model follows an example more than a
 * rule (the E4B's pool, 2026-12-09). One or two for each work, on topics and actions of their own: never a request of
 * the user suite said again, or the suite would measure the examples (review).
 */
internal object RouteExamples {
    private class Example(
        val request: String,
        val work: WorkKind,
        val skill: String? = null
    )

    private val ALL = listOf(
        Example(request = "fix the spelling in my essay draft", work = WorkKind.WRITE),
        Example(
            request = "draw how an order goes from cart to delivery",
            work = WorkKind.WRITE,
            skill = FLOWCHART
        ),
        Example(request = "quiz me on my anatomy note", work = WorkKind.WRITE, skill = CARDS),
        Example(request = "rename my note Draft 3 to Final", work = WorkKind.ORGANIZE),
        Example(request = "which of my projects has the earliest deadline?", work = WorkKind.ASK),
        Example(request = "¿en qué nota hablé de los impuestos?", work = WorkKind.ASK),
        Example(request = "which folders hold most of my notes?", work = WorkKind.OVERVIEW),
        Example(request = "is there a dark mode?", work = WorkKind.HELP),
        Example(request = "look up today's euro to dollar rate online", work = WorkKind.WEB),
        Example(request = "split the screen in two", work = WorkKind.APP),
        Example(request = "order me a pizza for tonight", work = WorkKind.TALK),
        Example(request = "cuéntame un chiste", work = WorkKind.TALK)
    )

    /**
     * The examples as turns of the chat, each request with the reply [replyOf] writes for its work and skill; one whose
     * skill the vault does not offer ([skills]) is left out.
     */
    fun messagesOf(
        skills: Set<String>,
        replyOf: (WorkKind, String?) -> String
    ): List<ChatMessage> = ALL
        .filter {
            it.skill == null || it.skill in skills
        }
        .flatMap {
            listOf(
                ChatMessage(role = ChatRole.USER, text = "Request: ${it.request}"),
                ChatMessage(
                    role = ChatRole.ASSISTANT,
                    text = replyOf(it.work, it.skill)
                )
            )
        }

    private const val FLOWCHART = "flowchart"
    private const val CARDS = "study cards"
}
