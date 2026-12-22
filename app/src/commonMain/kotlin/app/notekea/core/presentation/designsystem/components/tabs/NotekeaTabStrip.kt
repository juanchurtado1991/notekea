package app.notekea.core.presentation.designsystem.components.tabs

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuButton
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.designsystem.theme.chromeSurface
import app.notekea.core.presentation.designsystem.theme.motionTween
import app.notekea.core.presentation.platform.LocalTitleBarSpace
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val FADE_WIDTH_DP = 40
private const val PREVIEW_CLOSE = "Close tab"
private const val PREVIEW_UNSAVED = "Unsaved changes"
private const val SETTLE_MILLIS = 500L
private const val STRIP_HEIGHT_DP = 34

private val PREVIEW_TABS = listOf(
    NotekeaTabStripItem("a", "Pricing ideas", NotekeaIcons.Note),
    NotekeaTabStripItem(
        "b",
        "2026-10-23",
        NotekeaIcons.Note,
        PREVIEW_UNSAVED
    ),
    NotekeaTabStripItem("c", "plate.png", NotekeaIcons.ImageFile)
)

/**
 * Document tabs above an editor pane, the [selectedIndex] one rising into the pane's surface. The middle or the close
 * button closes a tab ([onClose]), a right click opens [menuOf]'s sections, a drag along the row reorders ([onReorder])
 * and one off the row reports where it ends ([onDrop]). A button named [allTabsLabel] lists every tab.
 */
@Composable
fun NotekeaTabStrip(
    tabs: List<NotekeaTabStripItem>,
    selectedIndex: Int,
    isActive: Boolean,
    closeLabel: String,
    onSelect: (Int) -> Unit,
    onClose: (Int) -> Unit,
    onDrop: (index: Int, windowPosition: Offset) -> Unit,
    onReorder: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
    menuOf: (Int) -> List<List<NotekeaMenuItem>> = { emptyList() },
    allTabsLabel: String? = null,
    trailing: @Composable () -> Unit = {}
) {
    val targets = remember { TabDropTargets() }

    val keys = tabs.map { it.key }

    val release = rememberTabRelease(targets, onReorder, onDrop)

    SettleTabDrag(targets, keys)

    val scroll = rememberScrollState()
    val titleBar = LocalTitleBarSpace.current

    Box(
        modifier
            .fillMaxWidth()
            .height(height = STRIP_HEIGHT_DP.dp)
            .background(MaterialTheme.colorScheme.chromeSurface)
    ) {
        // On macOS the strip is the title row (1A): its empty part moves the window, under the tabs.
        titleBar?.dragArea(Modifier.matchParentSize())

        Row(
            Modifier.fillMaxSize().padding(start = titleBar?.leading ?: 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) {
                ScrollingTabs(
                    tabs,
                    StripLook(
                        selectedIndex,
                        isActive,
                        closeLabel
                    ),
                    targets,
                    scroll,
                    menuOf,
                    onSelect,
                    onClose,
                    release,
                    trailing
                )

                if (scroll.canScrollForward) {
                    OverflowFade(
                        Modifier.align(Alignment.CenterEnd)
                    )
                }
            }

            if (allTabsLabel != null && (scroll.canScrollForward || scroll.canScrollBackward)) {
                AllTabsButton(
                    tabs,
                    selectedIndex,
                    allTabsLabel,
                    onSelect
                )
            }
        }
    }
}

/** The tabs in their scrolling row, the [trailing] button after the last one. */
@Composable
private fun ScrollingTabs(
    tabs: List<NotekeaTabStripItem>,
    look: StripLook,
    targets: TabDropTargets,
    scroll: ScrollState,
    menuOf: (Int) -> List<List<NotekeaMenuItem>>,
    onSelect: (Int) -> Unit,
    onClose: (Int) -> Unit,
    release: () -> Unit,
    trailing: @Composable () -> Unit
) {
    val keys = tabs.map { it.key }
    val drag = targets.dragOf(keys)
    val selectedIndex = look.selectedIndex

    Row(
        Modifier
            .fillMaxWidth()
            .height(height = STRIP_HEIGHT_DP.dp)
            .onGloballyPositioned { targets.row = it.boundsInWindow() }
            .horizontalScroll(scroll),
        verticalAlignment = Alignment.Bottom
    ) {
        tabs.forEachIndexed { index, tab ->
            key(tab.key) {
                DraggableTab(
                    tab,
                    index,
                    index == selectedIndex,
                    look.isActive,
                    index != selectedIndex &&
                        index + 1 != selectedIndex &&
                        index < tabs.lastIndex,
                    look.closeLabel,
                    targets,
                    menuOf(index),
                    { onSelect(index) },
                    { onClose(index) },
                    { start ->
                        targets.drag = TabDrag(index, keys, start)
                    },
                    release,
                    drag
                )
            }
        }

        Box(
            Modifier.height(STRIP_HEIGHT_DP.dp),
            Alignment.Center
        ) { trailing() }
    }
}

/** The strip's background fading in over the tabs' end, where more tabs are out of view. */
@Composable
private fun OverflowFade(modifier: Modifier) {
    val background = MaterialTheme.colorScheme.chromeSurface

    Box(
        modifier
            .width(width = FADE_WIDTH_DP.dp)
            .height(height = STRIP_HEIGHT_DP.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(background.copy(0f), background)
                )
            )
    )
}

/** ⌄: the menu of every open tab with its icon, the selected one in the theme's accent; picking one selects it. */
@Composable
private fun AllTabsButton(
    tabs: List<NotekeaTabStripItem>,
    selectedIndex: Int,
    label: String,
    onSelect: (Int) -> Unit
) {
    NotekeaMenuButton(
        NotekeaIcons.Collapse,
        label,
        listOf(
            tabs.mapIndexed { index, tab ->
                NotekeaMenuItem(
                    tab.label,
                    { onSelect(index) },
                    tab.icon,
                    isCurrent = index == selectedIndex
                )
            }
        ),
        takesFocus = false
    )
}

/**
 * What happens when the dragged tab is let go: off the row it goes to [onDrop] at once; on the row it glides into its
 * place, which goes to [onReorder] when it is a new one.
 */
@Composable
private fun rememberTabRelease(
    targets: TabDropTargets,
    onReorder: (from: Int, to: Int) -> Unit,
    onDrop: (index: Int, windowPosition: Offset) -> Unit
): () -> Unit {
    val scope = rememberCoroutineScope()
    val currentOnReorder by rememberUpdatedState(onReorder)
    val currentOnDrop by rememberUpdatedState(onDrop)

    val glide by rememberUpdatedState(
        motionTween<Offset>(NotekeaDimensions.MOTION_SHORT_MILLIS)
    )

    return remember(targets, scope) {
        release@{
            val drag = targets.drag ?: return@release

            if (!targets.row.contains(drag.pointer)) {
                targets.drag = null
                currentOnDrop(drag.index, drag.pointer)
                return@release
            }

            val slot = targets.slotOf(drag)
            drag.landing = slot

            scope.launch {
                Animatable(initialValue = drag.travel, typeConverter = Offset.VectorConverter)
                    .animateTo(
                        Offset(
                            targets.glideTo(slot, drag),
                            0f
                        ),
                        glide
                    ) { drag.travel = value }

                if (slot == drag.index) targets.drag = null else currentOnReorder(drag.index, slot)
            }
        }
    }
}

/**
 * Lets the drag go once the tabs took their new order ([keys] changed), or after a while if they never do, so the tabs
 * slid aside go back to their places.
 */
@Composable
private fun SettleTabDrag(targets: TabDropTargets, keys: List<Any>) {
    val landing = targets.drag?.landing

    LaunchedEffect(keys, landing) {
        if (targets.drag?.keys != keys) {
            targets.drag = null
        } else if (landing != null) {
            delay(SETTLE_MILLIS)
            targets.drag = null
        }
    }
}

@Preview
@Composable
private fun NotekeaTabStripPreview() {
    NotekeaPreviewThemes {
        NotekeaTabStrip(
            PREVIEW_TABS,
            1,
            true,
            PREVIEW_CLOSE,
            {},
            {},
            { _, _ -> },
            { _, _ -> }
        )
    }
}

@Preview
@Composable
private fun NotekeaTabStripInactivePreview() {
    NotekeaPreviewThemes {
        NotekeaTabStrip(
            PREVIEW_TABS,
            0,
            false,
            PREVIEW_CLOSE,
            {},
            {},
            { _, _ -> },
            { _, _ -> }
        )
    }
}
