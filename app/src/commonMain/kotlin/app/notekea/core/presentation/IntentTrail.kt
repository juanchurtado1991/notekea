package app.notekea.core.presentation

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.concurrent.Volatile

/**
 * Each intent's name (`Editor: OnSaveShortcut`), never its content, without [FeedIntent]s: for crash reports
 * ([listener]) and tips ([steps]).
 */
object IntentTrail {
    @Volatile
    var listener: ((step: String) -> Unit)? = null

    private val recorded = MutableSharedFlow<String>(
        extraBufferCapacity = BUFFERED_STEPS,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    /** From now on, as they come. */
    val steps: SharedFlow<String> = recorded.asSharedFlow()

    fun record(owner: Any, intent: Any?) {
        if (intent is FeedIntent) return
        val screen = owner::class.simpleName.orEmpty().removeSuffix(VIEW_MODEL_SUFFIX)
        val step = "$screen: ${intent?.let { it::class.simpleName }}"
        listener?.invoke(step)
        recorded.tryEmit(step)
    }

    private const val VIEW_MODEL_SUFFIX = "ViewModel"
    private const val BUFFERED_STEPS = 64
}
