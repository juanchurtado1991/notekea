package app.notekea.feature.search.presentation.switcher

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.ui.mvi.FeedIntent

sealed interface QuickSwitcherIntent {
    data object OnClose : QuickSwitcherIntent

    data object OnConfirm : QuickSwitcherIntent

    data object OnModeSwitch : QuickSwitcherIntent

    data class OnNotesChange(val notes: Collection<NoteEntry>) :
        QuickSwitcherIntent,
        FeedIntent

    data class OnIndexChange(val isReady: Boolean) :
        QuickSwitcherIntent,
        FeedIntent

    data class OnOpen(
        val mode: QuickSwitcherMode,
        val query: String = "",
        val purpose: QuickSwitcherPurpose = QuickSwitcherPurpose.OPEN
    ) : QuickSwitcherIntent

    data class OnQueryChange(val query: String) : QuickSwitcherIntent

    data class OnRowClick(val path: RelativePath) : QuickSwitcherIntent

    data class OnSelectionMove(val step: Int) : QuickSwitcherIntent
}
