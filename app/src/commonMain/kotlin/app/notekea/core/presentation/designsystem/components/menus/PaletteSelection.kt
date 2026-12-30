package app.notekea.core.presentation.designsystem.components.menus

fun paletteSelectionMoved(selected: Int, step: Int, count: Int): Int = if (count == 0) {
    selected
} else {
    (selected + step).mod(count)
}

fun <T> paletteSelectionKept(rows: List<T>, isSame: (T, T) -> Boolean, selected: T?): Int =
    if (selected == null) 0 else rows.indexOfFirst { isSame(it, selected) }.coerceAtLeast(0)
