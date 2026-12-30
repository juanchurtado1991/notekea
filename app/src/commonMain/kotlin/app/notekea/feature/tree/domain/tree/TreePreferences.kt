package app.notekea.feature.tree.domain.tree

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.sidepanel.SidePanelPreferences

data class TreePreferences(
    val expandedFolders: Set<RelativePath>,
    val sort: TreeSort,
    val sidebarWidthDp: Int = DEFAULT_SIDEBAR_WIDTH_DP,
    val isSidebarCollapsed: Boolean = false
) {
    companion object {
        const val DEFAULT_SIDEBAR_WIDTH_DP = SidePanelPreferences.DEFAULT_WIDTH_DP
        const val MAX_SIDEBAR_WIDTH_DP = 480
        const val MIN_SIDEBAR_WIDTH_DP = 200

        const val SIDEBAR_OVERLAY_BELOW_DP = 760
        val DEFAULT = TreePreferences(emptySet(), TreeSort.NAME)

        fun clampSidebarWidth(widthDp: Int): Int = widthDp.coerceIn(MIN_SIDEBAR_WIDTH_DP, MAX_SIDEBAR_WIDTH_DP)
    }
}
