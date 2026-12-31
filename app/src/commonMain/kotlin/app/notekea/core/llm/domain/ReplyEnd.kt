package app.notekea.core.llm.domain

import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/** In the context of a reply being written, the engine says here that it had no more room for it. */
class ReplyEnd(val cut: () -> Unit) : AbstractCoroutineContextElement(ReplyEnd) {
    companion object Key : CoroutineContext.Key<ReplyEnd>
}
