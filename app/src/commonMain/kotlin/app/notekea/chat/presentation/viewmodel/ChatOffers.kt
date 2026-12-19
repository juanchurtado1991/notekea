package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent

/**
 * What an answer offers to ask next: a help answer's request, and a page's section chosen by its buttons. Each is
 * asked as a turn that follows the answer ([onAsk]: the entry, the request worked on, the message shown).
 */
internal class ChatOffers(
    private val host: ChatHost,
    private val onAsk: (from: ChatEntry, request: String, message: String) -> Unit
) {
    /** The request a help answer offers ([entry]): asked, or left in the field to finish its "…". */
    fun offeredBy(entry: ChatEntry) {
        val request = entry.offered ?: return
        if (host.state.value.isAnswering) return
        if (UNFINISHED in request) return host.reduce { it.copy(question = request) }
        onAsk(entry, request, request)
    }

    /**
     * [text] asked as a turn that follows entry [id], of what it was asked of: a follow-up, the answer chosen of a
     * question back, the web's search; under an older answer too, that answer's (the review of 2026-12-19, P3).
     */
    fun followUp(id: Long, text: String) {
        val entry = host.state.value.entries.firstOrNull { it.id == id } ?: return
        onAsk(entry, entry.taskAnswered(reply = text), text)
    }

    // The person's words stay their message, in their language; the request the button words is the loop's task.
    fun chooseSection(intent: ChatIntent.OnSectionChoose) {
        val entry = host.state.value.entries.firstOrNull { it.id == intent.id } ?: return
        val section = entry.sectionAsked ?: return

        val request = SectionRequest.of(
            section = section,
            isWhole = intent.isWhole,
            isEvery = intent.isEvery,
            depth = intent.depth
        )

        onAsk(entry, request, entry.question)
    }

    private companion object {
        const val UNFINISHED = "…"
    }
}
