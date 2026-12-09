package app.notekea.chat.domain.loop.route

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/**
 * Requests already routed, shown to the router before the person's: a small model follows an example more than a
 * rule, and each rule added to the works' descriptions moved other requests (the E4B's pool, 2026-12-09). One for
 * each work and one at each border it confused, on topics of their own.
 */
internal object RouteExamples {
    private val ALL = listOf(
        "pon en orden los pasos de mi nota de jardinería" to WorkKind.WRITE,
        "write a note listing the songs from my guitar notes" to WorkKind.WRITE,
        "add the tag music to my piano notes" to WorkKind.ORGANIZE,
        "move my 2025 journal entries to Archive" to WorkKind.ORGANIZE,
        "what did I write about the budget of the boat trip?" to WorkKind.ASK,
        "¿qué le podría regalar a Marta según mis notas?" to WorkKind.ASK,
        "resume mis notas de viajes" to WorkKind.ASK,
        "how would you group my notes into folders?" to WorkKind.OVERVIEW,
        "how do I pin a note?" to WorkKind.HELP,
        "search the web for train times from Lisbon to Porto" to WorkKind.WEB,
        "open the settings" to WorkKind.APP,
        "hola, ¿qué tal tu día?" to WorkKind.TALK,
        "send an email to Luis about the review" to WorkKind.TALK
    )

    /** The examples as turns of the chat, each request with the reply [replyOf] writes for its work. */
    fun messagesOf(
        replyOf: (WorkKind) -> String
    ): List<ChatMessage> = ALL.flatMap { (request, work) ->
        listOf(
            ChatMessage(role = ChatRole.USER, text = "Request: $request"),
            ChatMessage(role = ChatRole.ASSISTANT, text = replyOf(work))
        )
    }
}
