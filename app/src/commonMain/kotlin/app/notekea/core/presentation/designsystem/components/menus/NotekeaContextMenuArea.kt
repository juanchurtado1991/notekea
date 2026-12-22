package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import app.notekea.core.presentation.designsystem.components.LocalFocusVisibility
import app.notekea.core.presentation.designsystem.components.followsFocusInput
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

// Past this a long item (a tab's name) ends in an ellipsis instead of widening the menu across the window.
private const val MENU_MAX_WIDTH_DP = 360
private const val PREVIEW_DELETE = "Delete note"
private const val PREVIEW_DELETE_SHORTCUT = "Delete"
private const val PREVIEW_HEIGHT_DP = 300
private const val PREVIEW_NEW_NOTE = "New note"
private const val PREVIEW_NEW_SHORTCUT = "Ctrl+N"
private const val PREVIEW_RENAME = "Rename"
private const val PREVIEW_RENAME_SHORTCUT = "F2"
private const val PREVIEW_REVEAL = "Show in Files"
private const val PREVIEW_ROW = "Right-click here"
private const val PREVIEW_WIDTH_DP = 320

/**
 * Wraps [content] with a context menu of [sections] that opens on a right click ([onOpenByPointer] runs first, to
 * select the clicked item), Shift+F10 or the Menu key; nested areas open only the innermost. Choosing an action closes
 * it unless it [NotekeaMenuItem.keepsMenuOpen]. With [takesFocus] false the keyboard stays where it was.
 */
@Composable
fun NotekeaContextMenuArea(
    sections: List<List<NotekeaMenuItem>>,
    modifier: Modifier = Modifier,
    state: NotekeaContextMenuState = remember { NotekeaContextMenuState() },
    onOpenByPointer: () -> Unit = {},
    takesFocus: Boolean = true,
    content: @Composable () -> Unit
) {
    NotekeaContextMenuArea(
        { sections },
        modifier,
        state,
        onOpenByPointer,
        takesFocus,
        content
    )
}

/** A [NotekeaContextMenuArea] whose sections are built ([menu]) only while it is open, for lists of many rows. */
@Composable
fun NotekeaContextMenuArea(
    menu: @Composable () -> List<List<NotekeaMenuItem>>,
    modifier: Modifier = Modifier,
    state: NotekeaContextMenuState = remember { NotekeaContextMenuState() },
    onOpenByPointer: () -> Unit = {},
    takesFocus: Boolean = true,
    content: @Composable () -> Unit
) {
    var areaHeight by remember { mutableIntStateOf(0) }

    Box(
        modifier
            .onSizeChanged { areaHeight = it.height }
            .onKeyEvent { event ->
                event.isContextMenuKey.also {
                    if (it) state.open(byKeyboard = true)
                }
            }.onSecondaryPress {
                onOpenByPointer()
                state.open(it)
            }
    ) {
        content()
        val position = state.position

        DropdownMenu(
            position != null,
            state::close,
            offset = menuOffset(
                position ?: Offset.Zero,
                areaHeight
            ),
            modifier = Modifier
                .widthIn(max = MENU_MAX_WIDTH_DP.dp)
                .followsFocusInput(LocalFocusVisibility.current),
            properties = PopupProperties(takesFocus || state.isByKeyboard),
            shape = MaterialTheme.shapes.small,
            containerColor = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                NotekeaDimensions.BorderWidth,
                MaterialTheme.colorScheme.outline
            )
        ) { MenuRows(menu(), state::close) }
    }
}

/** The rows of the menu's [sections], one submenu open at most. */
@Composable
private fun MenuRows(sections: List<List<NotekeaMenuItem>>, onChosen: () -> Unit) {
    // The label of the item whose submenu is open; hovering another item closes it, moving into the submenu does
    // not. A label, not the item: a choice in the submenu ("Start folded") rebuilds the items.
    var openSubmenu by remember { mutableStateOf<String?>(null) }

    var hasKeyboard by remember { mutableStateOf(false) }

    sections.forEachIndexed { index, items ->
        if (index > 0) NotekeaMenuDivider()

        items.forEach { item ->
            fun showSubmenu(withKeyboard: Boolean, label: String?) {
                openSubmenu = label
                hasKeyboard = withKeyboard
            }

            NotekeaMenuRow(
                item,
                onChosen,
                SubmenuControl(
                    openSubmenu == item.label,
                    hasKeyboard,
                    {
                        showSubmenu(false, item.label.takeIf { item.opensSubmenu })
                    },
                    { showSubmenu(true, item.label) },
                    { showSubmenu(false, null) }
                )
            )
        }
    }
}

/** The menu is laid out below its anchor, so the pointer position is turned into an offset from the anchor's bottom. */
@Composable
private fun menuOffset(position: Offset, areaHeight: Int): DpOffset = with(LocalDensity.current) {
    DpOffset(
        position.x.toDp(),
        (position.y - areaHeight).toDp()
    )
}

private fun Modifier.onSecondaryPress(onPress: (Offset) -> Unit): Modifier = pointerInput(onPress) {
    awaitEachGesture {
        val event = awaitPointerEvent()
        // A nested area (a row inside a list that has its own menu) handles the press first and consumes it.
        val isUnhandled = event.changes.none { it.isConsumed }

        val isSecondaryPress =
            event.type == PointerEventType.Press &&
                event.buttons.isSecondaryPressed &&
                isUnhandled

        if (isSecondaryPress) {
            event.changes.forEach { it.consume() }

            onPress(
                event.changes.first().position
            )
        }
    }
}

@Preview
@Composable
private fun NotekeaContextMenuAreaPreview() {
    val state = remember {
        NotekeaContextMenuState().apply { open() }
    }

    NotekeaPreviewThemes {
        Box(
            Modifier.size(PREVIEW_WIDTH_DP.dp, PREVIEW_HEIGHT_DP.dp)
        ) {
            NotekeaContextMenuArea(
                listOf(
                    listOf(
                        NotekeaMenuItem(
                            PREVIEW_NEW_NOTE,
                            {},
                            NotekeaIcons.NewNote,
                            PREVIEW_NEW_SHORTCUT
                        )
                    ),
                    listOf(
                        NotekeaMenuItem(
                            PREVIEW_RENAME,
                            {},
                            NotekeaIcons.Rename,
                            PREVIEW_RENAME_SHORTCUT
                        ),
                        NotekeaMenuItem(
                            PREVIEW_REVEAL,
                            {},
                            NotekeaIcons.Reveal
                        )
                    ),
                    listOf(
                        NotekeaMenuItem(
                            PREVIEW_DELETE,
                            {},
                            NotekeaIcons.Delete,
                            PREVIEW_DELETE_SHORTCUT,
                            true
                        )
                    )
                ),
                state = state
            ) { Text(PREVIEW_ROW) }
        }
    }
}
