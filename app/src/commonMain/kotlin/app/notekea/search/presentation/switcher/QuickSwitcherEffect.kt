package app.notekea.search.presentation.switcher

import app.notekea.core.notes.domain.RelativePath

sealed interface QuickSwitcherEffect {
    data class OpenNote(val path: RelativePath, val passage: IntRange? = null) : QuickSwitcherEffect

    data class LinkNote(val path: RelativePath) : QuickSwitcherEffect

    data object Dismissed : QuickSwitcherEffect
}
