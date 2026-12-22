package app.notekea.core.presentation.designsystem.gallery

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaCard
import app.notekea.core.presentation.designsystem.components.NotekeaConfirmDialog
import app.notekea.core.presentation.designsystem.components.NotekeaGridSizePicker
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.layout.NotekeaSplitPane
import app.notekea.core.presentation.designsystem.components.layout.PaneSide
import app.notekea.core.presentation.designsystem.components.markdown.NotekeaMarkdown
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuArea
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuBelow
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuButton
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

@Composable
internal fun MarkdownSection() {
    NotekeaCard {
        NotekeaMarkdown(
            MARKDOWN_SAMPLE,
            Modifier.padding(NotekeaDimensions.SpacingM)
        )
    }
}

@Composable
internal fun ContextMenuSection() {
    val sections = listOf(
        listOf(
            NotekeaMenuItem(
                BUTTON_NEW_NOTE,
                {},
                NotekeaIcons.NewNote,
                BUTTON_NEW_NOTE_SHORTCUT
            )
        ),
        listOf(
            NotekeaMenuItem(
                MENU_RENAME,
                {},
                NotekeaIcons.Rename,
                MENU_RENAME_SHORTCUT
            ),
            NotekeaMenuItem(MENU_REVEAL, {}, NotekeaIcons.Reveal)
        ),
        listOf(
            NotekeaMenuItem(
                BUTTON_DELETE,
                {},
                NotekeaIcons.Delete,
                MENU_DELETE_SHORTCUT,
                true
            )
        )
    )

    NotekeaContextMenuArea(sections) {
        NotekeaCard {
            Text(
                MENU_AREA,
                Modifier.padding(NotekeaDimensions.SpacingM)
            )
        }
    }

    MenuButtonSample()

    NotekeaMenuBelow(sections, NotekeaDimensions.PushButtonHeight) { open ->
        NotekeaButton(
            MENU_AREA,
            open,
            style = NotekeaButtonStyle.SECONDARY
        )
    }
}

@Composable
private fun MenuButtonSample() {
    var isByName by remember { mutableStateOf(true) }

    NotekeaMenuButton(
        if (isByName) NotekeaIcons.SortByName else NotekeaIcons.SortByModified,
        if (isByName) MENU_SORTED_BY_NAME else MENU_SORTED_BY_DATE,
        listOf(
            listOf(
                NotekeaMenuItem(
                    MENU_SORT_NAME,
                    { isByName = true },
                    isChecked = isByName
                ),
                NotekeaMenuItem(
                    MENU_SORT_DATE,
                    { isByName = false },
                    isChecked = !isByName
                )
            ),
            listOf(
                NotekeaMenuItem(
                    MENU_TABLE,
                    {},
                    supportingText = MENU_TABLE_HINT,
                    submenu = { onChosen ->
                        NotekeaGridSizePicker(
                            GRID_COLUMNS,
                            GRID_ROWS,
                            { columns, rows -> "$columns × $rows" },
                            { _, _ -> onChosen() }
                        )
                    }
                )
            )
        )
    )
}

@Composable
internal fun ConfirmDialogSection() {
    var isOpen by remember { mutableStateOf(false) }

    NotekeaButton(
        DIALOG_OPEN,
        { isOpen = true },
        style = NotekeaButtonStyle.SECONDARY
    )

    if (isOpen) {
        NotekeaConfirmDialog(
            DIALOG_TITLE,
            DIALOG_MESSAGE,
            BUTTON_DELETE,
            BUTTON_CANCEL,
            { isOpen = false },
            { isOpen = false },
            isDestructive = true
        )
    }
}

@Composable
internal fun SplitPaneSection() {
    var isVisible by remember { mutableStateOf(true) }

    var width by remember { mutableStateOf(SPLIT_MIN_DP.dp) }

    var side by remember { mutableStateOf(PaneSide.START) }

    var isOverlay by remember { mutableStateOf(false) }

    Row {
        NotekeaIconButton(
            NotekeaIcons.HideSidebar,
            SPLIT_TOGGLE,
            { isVisible = !isVisible }
        )

        NotekeaIconButton(
            NotekeaIcons.SidePanel,
            SPLIT_SIDE,
            { side = if (side == PaneSide.START) PaneSide.END else PaneSide.START }
        )

        NotekeaIconButton(
            NotekeaIcons.Outline,
            SPLIT_OVERLAY,
            { isOverlay = !isOverlay }
        )
    }

    NotekeaCard {
        NotekeaSplitPane(
            width,
            { width = it },
            isVisible,
            SPLIT_MIN_DP.dp,
            SPLIT_MAX_DP.dp,
            {
                Text(
                    SPLIT_START,
                    Modifier.padding(NotekeaDimensions.SpacingS)
                )
            },
            {
                Text(
                    SPLIT_END,
                    Modifier.padding(NotekeaDimensions.SpacingS)
                )
            },
            Modifier.height(SPLIT_HEIGHT_DP.dp),
            side,
            isOverlay
        )
    }
}
