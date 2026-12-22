package app.notekea.editor.presentation.view

import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.OutlineHeading
import app.notekea.core.presentation.designsystem.theme.LocalReduceMotion
import app.notekea.editor.presentation.find.FindState
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.outline.OutlineTracker
import app.notekea.editor.presentation.view.EditorPageState.Companion.LEADING_ITEMS
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val CURSOR_MARGIN_DP = 48
private const val HEADING_MARGIN_DP = 8
private const val MATCH_SCROLL_MARGIN_DP = 96

/**
 * Where the list is scrolled: a note shown again returns to [memory] unless a place was just selected; the text field
 * is laid out even out of view to take the keyboard; the list follows the cursor to a block out of view.
 */
@Composable
internal fun FollowScroll(state: EditorState, page: EditorPageState, memory: ScrollMemory?) {
    val path = state.notePath
    val margin = with(LocalDensity.current) { CURSOR_MARGIN_DP.dp.toPx() }

    LaunchedEffect(page, path, state.isLoading) {
        if (path == null || state.isLoading) return@LaunchedEffect
        val list = page.listState

        snapshotFlow { list.layoutInfo.totalItemsCount }.first {
            it >= LEADING_ITEMS + page.items.count
        }

        page.showCursor(margin)

        // A place just selected is the one shown, and the place remembered must not pull the list back.
        if (!state.isRevealing) {
            val place = memory?.of(path) ?: ScrollMemory.Place()
            list.scrollToItem(place.item, place.offset)
        }

        launch {
            snapshotFlow { page.items.window.first }.drop(count = 1).collect {
                page.showCursor(margin)
            }
        }

        if (memory != null) {
            snapshotFlow { page.place() }.collect { memory.keep(path, it) }
        }
    }
}

/** Keeps the page still when the cursor moves to another block, whose key change would otherwise make it jump. */
@Composable
internal fun FollowWindow(page: EditorPageState) {
    val items = page.items
    val last = remember(page) { mutableStateOf(items) }

    SideEffect {
        val before = last.value
        if (before == items) return@SideEffect
        last.value = items
        val list = page.listState
        val block = before.window.first

        val isFieldFirst = before.isWindow(list.firstVisibleItemIndex - LEADING_ITEMS)

        val isFieldMoved =
            isFieldFirst &&
                items.window.first != block &&
                block < items.blocks.size

        if (isFieldMoved) {
            list.requestScrollToItem(
                LEADING_ITEMS + items.itemOf(block),
                list.firstVisibleItemScrollOffset
            )
        }
    }
}

/**
 * Tracks the outline's current heading in [tracker]: the last one at or above the top of the view, or the first while
 * its block is in view. A heading the outline asks for scrolls to the top and stays current while the view stays.
 */
@Composable
internal fun FollowOutline(state: EditorState, page: EditorPageState, tracker: OutlineTracker) {
    val margin = with(LocalDensity.current) { HEADING_MARGIN_DP.dp.toPx() }
    val currentState = rememberUpdatedState(state)
    val revealed = remember(page) { mutableStateOf<Pair<Int, ScrollMemory.Place>?>(null) }

    LaunchedEffect(tracker, page) {
        tracker.onReveal { heading ->
            if (heading.offset > page.buffer.text.length) return@onReveal

            page.show(
                heading.offset,
                page.toolbarHeight + margin
            )

            revealed.value = currentState.value.outline.indexOf(element = heading) to page.place()
        }
    }

    LaunchedEffect(tracker, page) {
        snapshotFlow {
            val outline = currentState.value.outline

            revealed
                .value
                ?.takeIf {
                    it.second == page.place() && it.first in outline.indices
                }?.first
                ?: page.headingAt(
                    outline,
                    page.toolbarHeight + margin + 1
                )
        }.collect { tracker.current = it }
    }
}

/** Scrolls the current match of [find] a little below the top of the editor whenever it changes. */
@Composable
internal fun FollowMatch(page: EditorPageState, find: FindState?) {
    val margin = with(LocalDensity.current) { MATCH_SCROLL_MARGIN_DP.dp.toPx() }
    val match = find?.current?.let { find.matches.getOrNull(it) }
    val isAnimated = !LocalReduceMotion.current

    LaunchedEffect(page, match) {
        if (match == null || match.first > page.buffer.text.length) return@LaunchedEffect
        page.show(match.first, margin, isAnimated)
    }
}

private fun EditorPageState.place(): ScrollMemory.Place = ScrollMemory.Place(
    listState.firstVisibleItemIndex,
    listState.firstVisibleItemScrollOffset
)

/**
 * The note's items in view below [top] pixels; the text field, kept composed out of view, counts as visible, so each
 * item's place decides.
 */
private fun EditorPageState.seen(top: Float = 0f): List<LazyListItemInfo> {
    val info = listState.layoutInfo
    val blocks = LEADING_ITEMS until LEADING_ITEMS + items.count

    return info.visibleItemsInfo.filter {
        it.index in blocks &&
            it.offset < info.viewportEndOffset &&
            it.offset + it.size > info.viewportStartOffset + top
    }
}

/** Scrolls so the character at [offset] of the note is [top] pixels below the top of the list. */
private suspend fun EditorPageState.show(offset: Int, top: Float, isAnimated: Boolean = false) {
    val item = items.itemOf(items.blocks.at(offset))
    val index = LEADING_ITEMS + item
    val padding = listState.layoutInfo.beforeContentPadding

    // The text field out of view has no layout to tell where its lines are: it is brought in first.
    val isFieldOutOfView = items.isWindow(item) && currentLayout() == null

    if (isFieldOutOfView) {
        listState.scrollToItem(
            index,
            (padding - top).roundToInt()
        )
    }

    val inItem = topIn(item, offset)

    val scrollOffset = (inItem + padding - top).roundToInt()

    if (isAnimated) {
        listState.animateScrollToItem(index, scrollOffset)
    } else {
        listState.scrollToItem(index, scrollOffset)
    }
}

/**
 * Brings the text field into view: its first line at the bottom when it is just below the view, else the cursor's line
 * near the top.
 */
private suspend fun EditorPageState.showCursor(margin: Float) {
    // What calls this follows state the list writes while it measures, and a list cannot be scrolled then.
    withFrameNanos {}

    val window = items.window
    val index = LEADING_ITEMS + window.first
    val seen = seen(toolbarHeight)

    if (seen.any { it.index == index }) return

    if (seen.lastOrNull()?.index == index - 1) {
        val info = listState.layoutInfo
        val offset = info.beforeContentPadding - info.viewportSize.height + margin

        listState.scrollToItem(
            index,
            offset.roundToInt()
        )
    } else {
        show(
            buffer.selection.start,
            toolbarHeight + margin
        )
    }
}

/**
 * The index of the heading of [outline] whose section is at [line]: the last one at or above it, else the first once in
 * view, else [OutlineTracker.NONE]. A drawn block counts whole.
 */
private fun EditorPageState.headingAt(outline: List<OutlineHeading>, line: Float): Int {
    val padding = listState.layoutInfo.beforeContentPadding
    val seen = seen()

    val above = seen
        .lastOrNull {
            it.offset + padding <= line
        }?.let { info ->
            val item = info.index - LEADING_ITEMS

            val limit = if (items.isWindow(item)) {
                val inField = currentLayout()?.let {
                    val lineIndex = it.getLineForVerticalPosition(
                        line - info.offset - padding
                    )

                    it.getLineEnd(lineIndex)
                }

                inField?.let { shown.toNote(it) } ?: shown.window.min
            } else {
                items.blocks.end(index = items.blockOf(item)) - 1
            }

            outline.indexOfLast { it.offset <= limit }
        }

    return above?.takeIf { it >= 0 }
        ?: outline
            .firstOrNull()
            ?.takeIf { first ->
                val item = LEADING_ITEMS + items.itemOf(items.blocks.at(first.offset))

                first.offset <= buffer.text.length && seen.any { it.index == item }
            }?.let { 0 }
        ?: OutlineTracker.NONE
}
