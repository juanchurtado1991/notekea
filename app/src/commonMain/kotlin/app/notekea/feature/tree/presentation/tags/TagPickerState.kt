package app.notekea.feature.tree.presentation.tags

data class TagPickerState(
    val isOpen: Boolean = false,
    val query: String = "",
    val rows: List<TagPickerRow> = emptyList(),
    val selectedIndex: Int = 0
)
