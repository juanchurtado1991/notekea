package app.notekea.shell.presentation.workspace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.notekea.cards.presentation.StudyViewModel
import app.notekea.charts.presentation.ChartsIntent
import app.notekea.charts.presentation.ChartsViewModel
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.graph.presentation.model.GraphIntent
import app.notekea.graph.presentation.viewmodel.GraphViewModel
import app.notekea.query.presentation.viewmodel.QueryViewModel
import app.notekea.search.presentation.switcher.QuickSwitcherIntent
import app.notekea.suggestions.presentation.SuggestionsViewModel
import app.notekea.tasks.presentation.TasksViewModel
import app.notekea.templates.presentation.TemplatePickerIntent
import app.notekea.tree.presentation.tags.TagPickerIntent
import app.notekea.tree.presentation.viewmodel.VaultTreeViewModel

/** The vault workspace's view models, one editor per pane, and what every tool tab does with them. */
internal class WorkspaceViewModels(
    val graph: GraphViewModel,
    val query: QueryViewModel,
    val tasks: TasksViewModel,
    val study: StudyViewModel,
    val suggestions: SuggestionsViewModel,
    val charts: ChartsViewModel,
    val tree: VaultTreeViewModel,
    val editors: PaneEditors,
    val onSwitcher: (QuickSwitcherIntent) -> Unit,
    val onTagPicker: (TagPickerIntent) -> Unit,
    val onTemplatePicker: (TemplatePickerIntent) -> Unit,
    val onClipRequest: () -> Unit
) {
    val workspace: WorkspaceViewModel get() = editors.workspace

    /** Opens [path] in a tab and sends [intent] to the editor of the pane that shows it. */
    fun openNote(path: RelativePath, intent: EditorIntent) {
        workspace.onIntent(WorkspaceIntent.OnOpen(path))
        editors.of(path).onIntent(intent)
    }

    /** The charts, the tabs and the graph follow the entry at [from] to its new name or place, [to]. */
    fun entryRenamed(from: RelativePath, to: RelativePath) {
        // Before the tabs, which open the chart at its new place: what is being edited in it is there already.
        charts.onIntent(ChartsIntent.OnMoved(from, to))
        workspace.onIntent(WorkspaceIntent.OnRenamed(from, to))
        // The graph follows its note to its new name rather than losing its center (the bug hunt, G6).
        graph.onIntent(GraphIntent.OnRenamed(from, to))
    }

    /** Every editor reads [path] again, which Notekea rewrote. */
    fun noteRewritten(path: RelativePath) {
        val rewritten = EditorIntent.OnNoteRewritten(path)
        editors.all.forEach { it.onIntent(rewritten) }
    }

    /** Whether a pane shows the tab of the tool at [tool] in front. */
    @Composable
    fun isShown(tool: RelativePath): Boolean {
        val tabs by workspace.state.collectAsState()
        return tabs.workspace.panes.any { it.activePath == tool }
    }
}
