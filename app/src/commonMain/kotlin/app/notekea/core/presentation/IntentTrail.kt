package app.notekea.core.presentation

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.concurrent.Volatile

/**
 * The person's steps as the app's ViewModels see them: each intent's name (`Editor: OnSaveShortcut`), never what it
 * carries, leaving out what the app feeds itself ([FeedIntent]): for the crash reports' last steps ([listener]), and
 * for the tips, which learn from [steps] what the person has used.
 */
object IntentTrail {
    @Volatile
    var listener: ((step: String) -> Unit)? = null

    private val recorded = MutableSharedFlow<String>(
        extraBufferCapacity = BUFFERED_STEPS,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    /** The person's steps from now on, as they come. */
    val steps: SharedFlow<String> = recorded.asSharedFlow()

    fun record(owner: Any, intent: Any?) {
        if (intent is FeedIntent) return
        val screen = owner::class.simpleName.orEmpty().removeSuffix(suffix = VIEW_MODEL_SUFFIX)
        val step = "$screen: ${intent?.let { it::class.simpleName }}"
        listener?.invoke(step)
        recorded.tryEmit(value = step)
    }

    private const val VIEW_MODEL_SUFFIX = "ViewModel"
    private const val BUFFERED_STEPS = 64
}
