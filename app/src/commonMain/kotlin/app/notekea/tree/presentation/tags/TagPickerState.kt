package app.notekea.tree.presentation.tags

/** [rows] are the tags matching [query], most used first, then the typed text as a new tag when the vault lacks it. */
data class TagPickerState(
    val isOpen: Boolean = false,
    val query: String = "",
    val rows: List<TagPickerRow> = emptyList(),
    val selectedIndex: Int = 0
)
