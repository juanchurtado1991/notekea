package app.notekea.core.common

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlin.coroutines.CoroutineContext

class InlineDispatcher : CoroutineDispatcher() {
    private var depth = 0

    val isRunning: Boolean get() = depth > 0

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        depth++
        block.run()
        depth--
    }
}
