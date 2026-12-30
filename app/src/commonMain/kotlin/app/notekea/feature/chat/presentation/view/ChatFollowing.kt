package app.notekea.feature.chat.presentation.view

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import app.notekea.feature.chat.presentation.model.ChatEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.drop

private const val TO_THE_END = 1_000_000f

@Composable
internal fun FollowNewest(list: LazyListState, entries: List<ChatEntry>) {
    val shown by rememberUpdatedState(entries)
    val follows = remember { mutableStateOf(true) }
    val isMoving = remember { mutableStateOf(false) }

    LaunchedEffect(list) {
        snapshotFlow { list.isScrollInProgress }.drop(count = 1).collect { isScrolling ->
            val isTheirs = !isScrolling && !isMoving.value
            if (isTheirs) follows.value = !list.canScrollForward
        }
    }

    // One scroll at a time, so none is cut short of the end.
    LaunchedEffect(list) {
        var size = 0

        snapshotFlow {
            val measured = list.layoutInfo.visibleItemsInfo.sumOf { it.size }
            Triple(shown.size, shown.lastOrNull(), measured)
        }.collect { (count, _, _) ->
            if (count != size) follows.value = true
            size = count

            // A scroll under way here is the person's, since ours ended before this change.
            val isFollowed =
                follows.value &&
                    count > 0 &&
                    !list.isScrollInProgress

            if (!isFollowed) return@collect
            isMoving.value = true

            try {
                toTheEnd(list, count - 1)
            } catch (interrupted: CancellationException) {
                currentCoroutineContext().ensureActive()
            } finally {
                isMoving.value = false
            }
        }
    }
}

private suspend fun toTheEnd(list: LazyListState, last: Int) {
    withFrameNanos { }
    val info = list.layoutInfo
    val isInView = info.visibleItemsInfo.any { it.index == last }
    val isFar = !isInView && info.totalItemsCount > last
    if (isFar) list.scrollToItem(last)
    list.scrollBy(TO_THE_END)
}
