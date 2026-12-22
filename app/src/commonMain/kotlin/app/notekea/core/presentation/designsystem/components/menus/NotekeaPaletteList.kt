package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val PREVIEW_MAX_HEIGHT_DP = 320
private const val ROW_CONTENT_TYPE = "row"
private val PREVIEW_ROWS = listOf("Arepas", "Cachapas", "Tequeños")

/**
 * The rows of a [NotekeaPalette], scrolling within [maxHeight] and keeping the row at [selectedIndex] in view as the
 * arrows move it; [key] tells the rows apart.
 */
@Composable
fun <T> NotekeaPaletteList(
    rows: List<T>,
    selectedIndex: Int,
    maxHeight: Dp,
    key: (T) -> Any,
    item: @Composable (index: Int, row: T) -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(selectedIndex, rows) {
        val isVisible = listState.layoutInfo.visibleItemsInfo.any {
            it.index == selectedIndex &&
                it.offset >= 0 &&
                it.offset + it.size <= listState.layoutInfo.viewportEndOffset
        }

        if (!isVisible) listState.scrollToItem(selectedIndex)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth().heightIn(max = maxHeight),
        verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
    ) {
        itemsIndexed(
            rows,
            { _, row -> key(row) },
            { _, _ -> ROW_CONTENT_TYPE }
        ) { index, row ->
            item(index, row)
        }
    }
}

@Preview
@Composable
private fun NotekeaPaletteListPreview() {
    NotekeaPreviewThemes {
        NotekeaPaletteList(
            PREVIEW_ROWS,
            1,
            PREVIEW_MAX_HEIGHT_DP.dp,
            { it }
        ) { index, row ->
            NotekeaPaletteItem(row, {}, selected = index == 1)
        }
    }
}
