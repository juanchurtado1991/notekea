package app.notekea.query.presentation.kanban

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import app.notekea.query.domain.BoardCard

/**
 * A card being dragged across the board: which, from which column, where the pointer took it ([grab], inside the card)
 * and is now ([at], in the window), so the board draws it floating above every column, and the column under [at].
 */
internal class KanbanDrag {
    /** Where each column is in the window, by its place on the board. */
    val places = mutableStateMapOf<Int, Rect>()

    var card by mutableStateOf<BoardCard?>(value = null)
        private set

    var from by mutableStateOf(value = -1)
        private set

    var grab by mutableStateOf(value = Offset.Zero)
        private set

    var size by mutableStateOf(value = IntSize.Zero)
        private set

    var at by mutableStateOf(value = Offset.Zero)
        private set

    /** The column under the pointer while a card is dragged. */
    val over: Int?
        get() = if (card == null) {
            null
        } else {
            places.entries.firstOrNull { it.value.contains(offset = at) }?.key
        }

    fun start(card: BoardCard, from: Int, grab: Offset, size: IntSize, at: Offset) {
        this.card = card
        this.from = from
        this.grab = grab
        this.size = size
        this.at = at
    }

    fun move(by: Offset) {
        at += by
    }

    /** Ends the drag: the column it was dropped on, unless it is the one it came from. */
    fun end(): Int? {
        val target = over?.takeIf { it != from }
        card = null
        return target
    }
}
