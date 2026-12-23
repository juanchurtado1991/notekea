package app.notekea.core.presentation.designsystem.components.menus

/** Moves a palette's [selected] row by [step] among [count] rows, wrapping around at both ends. */
fun paletteSelectionMoved(selected: Int, step: Int, count: Int): Int = if (count == 0) {
    selected
} else {
    (selected + step).mod(count)
}

/** Where [selected], chosen before a palette's [rows] changed under the same question, is now; else the first. */
fun <T> paletteSelectionKept(rows: List<T>, isSame: (T, T) -> Boolean, selected: T?): Int =
    if (selected == null) 0 else rows.indexOfFirst { isSame(it, selected) }.coerceAtLeast(0)
