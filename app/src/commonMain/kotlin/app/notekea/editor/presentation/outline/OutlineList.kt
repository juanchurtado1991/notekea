package app.notekea.editor.presentation.outline

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.OutlineHeading
import app.notekea.core.presentation.designsystem.components.NotekeaTreeItem
import app.notekea.core.presentation.designsystem.components.layout.NotekeaLazyScrollArea
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuArea
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.LocalReduceMotion
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.followItem
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.resources.Res
import app.notekea.resources.outline_go_to
import app.notekea.resources.outline_label
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.stringResource

private const val HEADING_ROW = "heading"
private val LIST_PADDING = PaddingValues(all = NotekeaDimensions.SpacingXs)

/**
 * The headings, indented by their depth. A row a click chose leaves the keyboard where it was (the editor takes it);
 * the keyboard's own row starts at the current heading each time the list takes focus.
 */
@Composable
internal fun OutlineList(
    outline: List<OutlineHeading>,
    current: () -> Int,
    focusRequester: FocusRequester,
    onHeadingClick: (Int) -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    var hasFocus by remember { mutableStateOf(value = false) }

    var focused by remember { mutableIntStateOf(value = 0) }

    val label = stringResource(resource = Res.string.outline_label)
    val goTo = stringResource(resource = Res.string.outline_go_to)

    FollowCurrent(
        listState = listState,
        index = {
            if (hasFocus) focused else current()
        }
    )

    val onFocusChange = { isFocused: Boolean ->
        if (isFocused && !hasFocus) {
            focused = current().coerceIn(minimumValue = 0, maximumValue = outline.lastIndex)
        }

        hasFocus = isFocused
    }

    val contentHeight =
        NotekeaDimensions.TreeRowHeight * outline.size + NotekeaDimensions.SpacingXs * 2

    NotekeaLazyScrollArea(state = listState, modifier = modifier, contentHeight = contentHeight) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = label }
                .outlineInput(
                    focusRequester = focusRequester,
                    onFocusChange = onFocusChange
                ) { event ->
                    outlineKey(event, focused, outline.size, {
                        focused = it
                    }, { onHeadingClick(focused) }, onLeave)
                },
            state = listState,
            contentPadding = LIST_PADDING
        ) {
            itemsIndexed(
                items = outline,
                key = { _, heading -> heading.offset },
                contentType = { _, _ -> HEADING_ROW }
            ) { index, heading ->
                val isCurrent by remember(index, current) {
                    derivedStateOf {
                        index == current()
                    }
                }

                OutlineRow(
                    heading = heading,
                    isCurrent = isCurrent,
                    isFocused = hasFocus && index == focused,
                    goTo = goTo,
                    onClick = { onHeadingClick(index) }
                )
            }
        }
    }
}

/** A heading, indented by its depth, with its menu. */
@Composable
private fun OutlineRow(
    heading: OutlineHeading,
    isCurrent: Boolean,
    isFocused: Boolean,
    goTo: String,
    onClick: () -> Unit
) {
    NotekeaContextMenuArea(
        sections = listOf(
            listOf(
                NotekeaMenuItem(label = goTo, onClick = onClick)
            )
        )
    ) {
        NotekeaTreeItem(
            label = heading.text,
            icon = null,
            depth = heading.depth,
            onClick = onClick,
            selected = isCurrent,
            focused = isFocused
        )
    }
}

/** The outline is one focus stop that handles its own keys ([onKey]); [onFocusChange] says whether it has focus. */
private fun Modifier.outlineInput(
    focusRequester: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
    onKey: (KeyEvent) -> Boolean
): Modifier = focusRequester(focusRequester = focusRequester)
    .onFocusChanged { onFocusChange(it.hasFocus) }
    .focusable()
    .onKeyEvent(onKeyEvent = onKey)

/** Keeps the row at [index] (the current heading, or the keyboard's row) in view when it changes. */
@Composable
private fun FollowCurrent(listState: LazyListState, index: () -> Int) {
    val reduceMotion = LocalReduceMotion.current
    val currentIndex by rememberUpdatedState(newValue = index)

    LaunchedEffect(listState, reduceMotion) {
        snapshotFlow { currentIndex() }.collectLatest { row ->
            val isVisible = listState.layoutInfo.visibleItemsInfo.any {
                it.index == row && it.offset >= 0
            }

            if (row >= 0 && !isVisible) {
                listState.followItem(index = row, reduceMotion = reduceMotion)
            }
        }
    }
}

/**
 * The outline's keys: Up, Down, Home and End move the keyboard's row ([onMove]); Enter chooses it ([onChoose]) and Esc
 * leaves the list ([onLeave]). Returns whether the key was handled, so other keys reach the window's shortcuts.
 */
private fun outlineKey(
    event: KeyEvent,
    focused: Int,
    count: Int,
    onMove: (Int) -> Unit,
    onChoose: () -> Unit,
    onLeave: () -> Unit
): Boolean {
    val isIgnored = event.type != KeyEventType.KeyDown || count == 0
    if (isIgnored) return false

    val move = when (event.key) {
        Key.DirectionUp -> focused - 1
        Key.DirectionDown -> focused + 1
        Key.MoveHome -> 0
        Key.MoveEnd -> count - 1
        else -> null
    }

    val action = when (event.key) {
        Key.Enter, Key.NumPadEnter -> onChoose
        Key.Escape -> onLeave
        else -> null
    }

    move?.let {
        onMove(
            it.coerceIn(
                minimumValue = 0,
                maximumValue = count - 1
            )
        )
    }

    action?.invoke()

    return move != null || action != null
}

@Preview
@Composable
private fun OutlineListPreview() {
    NotekeaPreviewThemes {
        Column {
            OutlineList(
                outline = EditorPreviewData.outline,
                current = { 1 },
                focusRequester = remember { FocusRequester() },
                onHeadingClick = {},
                onLeave = {}
            )
        }
    }
}
