package app.notekea.feature.editor.presentation.view

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import app.notekea.feature.editor.domain.editing.TableCell

@Stable
internal class CellPlace {
    var container: LayoutCoordinates? = null

    private var placed: Placed? by mutableStateOf(null)

    fun of(cell: TableCell): Rect? = placed
        ?.takeIf {
            it.row == cell.row && it.column == cell.column
        }?.rect

    fun watch(row: Int, column: Int): Modifier = Modifier.onGloballyPositioned { cell ->
        val rect = container
            ?.takeIf { it.isAttached }
            ?.localBoundingBoxOf(sourceCoordinates = cell, clipBounds = false)

        if (rect != null) {
            placed = Placed(row, column, rect)
        }
    }

    private data class Placed(
        val row: Int,
        val column: Int,
        val rect: Rect
    )
}
