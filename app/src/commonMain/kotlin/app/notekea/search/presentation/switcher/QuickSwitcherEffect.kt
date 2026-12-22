package app.notekea.search.presentation.switcher

import app.notekea.core.notes.domain.RelativePath

sealed interface QuickSwitcherEffect {
    /** A result was chosen: the workspace opens the note, at its [passage] if any, and selects it in the tree. */
    data class OpenNote(
        val path: RelativePath,
        val passage: IntRange? = null
    ) : QuickSwitcherEffect

    /** A note was chosen to be linked from the open note. */
    data class LinkNote(val path: RelativePath) : QuickSwitcherEffect

    /** Closed without choosing: whatever had the keyboard before gets it back. */
    data object Dismissed : QuickSwitcherEffect
}
