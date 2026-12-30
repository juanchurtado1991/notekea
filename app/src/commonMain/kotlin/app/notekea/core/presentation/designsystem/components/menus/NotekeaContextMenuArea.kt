package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import app.notekea.core.presentation.designsystem.components.LocalFocusVisibility
import app.notekea.core.presentation.designsystem.components.followsFocusInput
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val MENU_MAX_WIDTH_DP = 360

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
            offset = menuOffset(position ?: Offset.Zero, areaHeight),
            modifier = Modifier
                .widthIn(max = MENU_MAX_WIDTH_DP.dp)
                .followsFocusInput(LocalFocusVisibility.current),
            properties = PopupProperties(takesFocus || state.isByKeyboard),
            shape = MaterialTheme.shapes.small,
            containerColor = MaterialTheme.colorScheme.surface,
            border = BorderStroke(NotekeaDimensions.BorderWidth, MaterialTheme.colorScheme.outline)
        ) { MenuRows(menu(), state::close) }
    }
}

@Composable
private fun MenuRows(sections: List<List<NotekeaMenuItem>>, onChosen: () -> Unit) {
    // A label, not the item: choosing in a submenu rebuilds the items.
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

@Composable
private fun menuOffset(position: Offset, areaHeight: Int): DpOffset = with(LocalDensity.current) {
    DpOffset(position.x.toDp(), (position.y - areaHeight).toDp())
}

private fun Modifier.onSecondaryPress(onPress: (Offset) -> Unit): Modifier = pointerInput(onPress) {
    awaitEachGesture {
        val event = awaitPointerEvent()
        // A nested area handles the press first and consumes it.
        val isUnhandled = event.changes.none { it.isConsumed }

        val isSecondaryPress =
            event.type == PointerEventType.Press &&
                event.buttons.isSecondaryPressed &&
                isUnhandled

        if (isSecondaryPress) {
            event.changes.forEach { it.consume() }

            onPress(event.changes.first().position)
        }
    }
}
