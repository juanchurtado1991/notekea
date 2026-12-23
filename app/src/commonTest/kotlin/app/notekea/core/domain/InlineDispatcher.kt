package app.notekea.core.domain

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlin.coroutines.CoroutineContext

/** Runs its work where it is given, and tells while it does ([isRunning]): what a test of who does a work asks. */
class InlineDispatcher : CoroutineDispatcher() {
    private var depth = 0

    val isRunning: Boolean get() = depth > 0

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        depth++
        block.run()
        depth--
    }
}
