package app.notekea.shell.presentation.workspace

import androidx.compose.ui.graphics.ImageBitmap
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.notes.domain.sidepanel.SidePanelPreferences
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.tabs.TabKind
import app.notekea.tree.presentation.filepreview.FilePreview

/**
 * [workspace] is restored from the last run once [tree] has loaded ([isRestored]), without the tabs of files that are
 * gone. [covers] holds null for a card without a picture.
 */
data class WorkspaceState(
    val workspace: Workspace = Workspace.EMPTY,
    val isRestored: Boolean = false,
    val tree: VaultTree = VaultTree.EMPTY,
    val previews: Map<RelativePath, FilePreview> = emptyMap(),
    val covers: Map<RelativePath, ImageBitmap?> = emptyMap(),
    val sidePanel: SidePanelPreferences = SidePanelPreferences.DEFAULT
) {
    /** The active tab's name, a note without its extension; null without tabs. */
    val activeTabName: String?
        get() = workspace
            .activePath
            ?.takeIf {
                it !in Workspace.TOOL_TABS
            }?.let {
                if (kindOf(path = it) == TabKind.NOTE) it.nameWithoutExtension else it.name
            }

    /** The active pane's note, or the other pane's when the active tab shows no note. */
    val noteShown: RelativePath?
        get() = (listOf(workspace.activePath) + workspace.panes.map { it.activePath }).firstOrNull {
            it != null && kindOf(path = it) == TabKind.NOTE
        }

    /** Where a tool's tab can write: [noteShown], or else the last note open in a tab. */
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
        Workspace.SUGGESTIONS -> TabKind.SUGGESTIONS
        in tree.notes -> TabKind.NOTE
        in tree.attachments if path.isChart -> TabKind.CHART
        in tree.attachments -> TabKind.FILE
        in tree.folders -> TabKind.FOLDER
        else -> if (path.isMarkdown) TabKind.NOTE else TabKind.MISSING
    }
}

// A `.canvas` file: a chart, shown in its editor.
