package app.notekea.feature.search.presentation.switcher

data class QuickSwitcherState(
    val isOpen: Boolean = false,
    val mode: QuickSwitcherMode = QuickSwitcherMode.NOTES,
    val query: String = "",
    val rows: List<QuickSwitcherRow> = emptyList(),
    val isAnswered: Boolean = false,
    val selectedIndex: Int = 0,
    val isSearching: Boolean = false,
    val hasUnexpectedError: Boolean = false,
    val purpose: QuickSwitcherPurpose = QuickSwitcherPurpose.OPEN,
    val isIndexReady: Boolean = true,
    val isMeaningOff: Boolean = false
) {
    val showsExactWords: Boolean
        get() =
            mode == QuickSwitcherMode.CONTENT &&
                query.isNotBlank() &&
                (!isIndexReady || isMeaningOff)
}
