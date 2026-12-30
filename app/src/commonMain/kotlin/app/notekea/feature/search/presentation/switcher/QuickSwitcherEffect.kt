package app.notekea.feature.search.presentation.switcher

import app.notekea.core.common.files.RelativePath

sealed interface QuickSwitcherEffect {
    data class OpenNote(val path: RelativePath, val passage: IntRange? = null) : QuickSwitcherEffect

    data class LinkNote(val path: RelativePath) : QuickSwitcherEffect

    data object Dismissed : QuickSwitcherEffect
}
