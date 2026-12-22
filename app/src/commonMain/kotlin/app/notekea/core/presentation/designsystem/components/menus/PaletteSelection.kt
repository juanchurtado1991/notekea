package app.notekea.core.presentation.designsystem.components.menus

/** Moves a palette's [selected] row by [step] among [count] rows, wrapping around at both ends. */
fun paletteSelectionMoved(selected: Int, step: Int, count: Int): Int = if (count == 0) {
    selected
} else {
    (selected + step).mod(count)
}
