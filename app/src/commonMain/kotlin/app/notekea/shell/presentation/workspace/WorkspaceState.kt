package app.notekea.shell.presentation.workspace

import androidx.compose.ui.graphics.ImageBitmap
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.VaultTree
import app.notekea.core.notes.domain.sidepanel.SidePanelPreferences
import app.notekea.feature.tree.presentation.filepreview.FilePreview
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.tabs.TabKind

data class WorkspaceState(
    val workspace: Workspace = Workspace.EMPTY,
    val isRestored: Boolean = false,
    val tree: VaultTree = VaultTree.EMPTY,
    val previews: Map<RelativePath, FilePreview> = emptyMap(),
    val covers: Map<RelativePath, ImageBitmap?> = emptyMap(),
    val sidePanel: SidePanelPreferences = SidePanelPreferences.DEFAULT
) {
    val activeTabName: String?
        get() = workspace
            .activePath
            ?.takeIf {
                it !in Workspace.TOOL_TABS
            }?.let {
                if (kindOf(path = it) == TabKind.NOTE) it.nameWithoutExtension else it.name
            }

    val noteShown: RelativePath?
        get() = (listOf(workspace.activePath) + workspace.panes.map { it.activePath }).firstOrNull {
            it != null && kindOf(path = it) == TabKind.NOTE
        }

    val noteAtHand: RelativePath?
        get() = noteShown ?: workspace
            .panes
            .flatMap { it.tabs }
            .lastOrNull {
                kindOf(path = it) == TabKind.NOTE
            }

    fun kindOf(path: RelativePath): TabKind = when (path) {
        Workspace.GRAPH -> TabKind.GRAPH
        Workspace.QUERY -> TabKind.QUERY
        Workspace.TASKS -> TabKind.TASKS
        Workspace.STUDY -> TabKind.STUDY
        Workspace.CHARTS -> TabKind.CHARTS
        Workspace.MEETINGS -> TabKind.MEETINGS
        Workspace.SUGGESTIONS -> TabKind.SUGGESTIONS
        in tree.notes -> TabKind.NOTE
        in tree.attachments if path.isChart -> TabKind.CHART
        in tree.attachments -> TabKind.FILE
        in tree.folders -> TabKind.FOLDER
        else -> if (path.isMarkdown) TabKind.NOTE else TabKind.MISSING
    }
}
