package app.notekea.shell.presentation.workspace

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.editor.presentation.view.EditorPaneTools
import app.notekea.feature.editor.presentation.viewmodel.EditorViewModel
import app.notekea.shell.presentation.tabs.DocumentFocus
import app.notekea.shell.presentation.tabs.TabKind

internal class PaneEditors(val workspace: WorkspaceViewModel, val all: List<EditorViewModel>) {
    val tools: List<EditorPaneTools> = all.map { EditorPaneTools() }

    val documents = DocumentFocus()

    val active: EditorViewModel
        get() = all[workspace.state.value.workspace.activePane]

    fun revealActiveFoot() {
        val state = workspace.state.value
        val path = state.workspace.activePath ?: return

        if (state.kindOf(path = path) == TabKind.NOTE) {
            tools[state.workspace.activePane].foot.reveal()
        }
    }

    fun of(path: RelativePath): EditorViewModel = all[
        workspace.state.value.workspace
            .paneOpening(path)
    ]
}
