package app.notekea.shell.presentation.workspace

import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.presentation.view.EditorPaneTools
import app.notekea.editor.presentation.viewmodel.EditorViewModel
import app.notekea.shell.presentation.tabs.DocumentFocus
import app.notekea.shell.presentation.tabs.TabKind

/**
 * One editor per pane of the [workspace], read from its current tabs, so a request sent right after opening a note
 * reaches the pane that shows it.
 */
internal class PaneEditors(
    val workspace: WorkspaceViewModel,
    val all: List<EditorViewModel>
) {
    /** Each pane's outline, scroll and foot, which its editor draws with. */
    val tools: List<EditorPaneTools> = all.map { EditorPaneTools() }

    /** The passage of a document to show, for what is not a note's editor. */
    val documents = DocumentFocus()

    val active: EditorViewModel
        get() = all[workspace.state.value.workspace.activePane]

    /** Scrolls the active pane's note to its foot, where its connections are; nothing with another tab in front. */
    fun revealActiveFoot() {
        val state = workspace.state.value
        val path = state.workspace.activePath ?: return

        if (state.kindOf(path = path) == TabKind.NOTE) {
            tools[state.workspace.activePane].foot.reveal()
        }
    }

    /** The editor of the pane that shows, or is about to show, the note at [path]. */
    fun of(path: RelativePath): EditorViewModel = all[
        workspace.state.value.workspace
            .paneOpening(path)
    ]
}
