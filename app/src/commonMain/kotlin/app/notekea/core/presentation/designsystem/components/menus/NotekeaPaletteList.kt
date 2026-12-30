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
import androidx.compose.ui.unit.Dp
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val ROW_CONTENT_TYPE = "row"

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
