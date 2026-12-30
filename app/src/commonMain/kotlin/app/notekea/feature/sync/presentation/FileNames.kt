package app.notekea.feature.sync.presentation

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import app.notekea.core.designsystem.components.focusBorder
import app.notekea.core.designsystem.components.layout.NotekeaLazyScrollArea
import app.notekea.core.designsystem.theme.NotekeaDimensions
import kotlinx.coroutines.launch

/** Past [maxHeight] it scrolls, or many files would push the buttons out of the window. */
@Composable
internal fun FileNames(names: List<String>, maxHeight: Dp) {
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()

    NotekeaLazyScrollArea(list, Modifier.fillMaxWidth().heightIn(max = maxHeight)) {
        LazyColumn(
            Modifier
                .fillMaxWidth()
                .focusBorder(color = MaterialTheme.colorScheme.primary, shape = MaterialTheme.shapes.small)
                .onKeyEvent { event ->
                    val distance = distanceOf(event.key, list).takeIf { event.type == KeyEventType.KeyDown }
                    distance?.let { scope.launch { list.scrollBy(it) } }
                    distance != null
                }.focusable(),
            list,
            verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
        ) {
            items(names) { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

private fun distanceOf(key: Key, list: LazyListState): Float? {
    val layout = list.layoutInfo
    val page = layout.viewportSize.height.toFloat()
    val row = (layout.visibleItemsInfo.firstOrNull()?.size ?: 0) + layout.mainAxisItemSpacing.toFloat()

    return when (key) {
        Key.DirectionUp -> -row
        Key.DirectionDown -> row
        Key.PageUp -> -page
        Key.PageDown -> page
        else -> null
    }
}
