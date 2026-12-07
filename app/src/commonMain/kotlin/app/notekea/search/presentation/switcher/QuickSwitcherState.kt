package app.notekea.search.presentation.switcher

/**
 * The quick switcher palette: [rows] answer [query] in [mode] once [isAnswered], and `Enter` opens [selectedIndex];
 * [isSearching] while a content search runs; [purpose], to open or link the note chosen; [showsExactWords] when
 * content search only has the exact words.
 */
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
