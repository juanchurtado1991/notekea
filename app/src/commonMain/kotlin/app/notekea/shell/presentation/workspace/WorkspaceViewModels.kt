package app.notekea.shell.presentation.workspace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.notekea.cards.presentation.StudyViewModel
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.viewmodel.EditorViewModel
import app.notekea.graph.presentation.viewmodel.GraphViewModel
import app.notekea.query.presentation.viewmodel.QueryViewModel
import app.notekea.search.presentation.switcher.QuickSwitcherIntent
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.tabs.DocumentFocus
import app.notekea.tasks.presentation.TasksViewModel
import app.notekea.templates.presentation.TemplatePickerIntent
import app.notekea.tree.presentation.tags.TagPickerIntent
import app.notekea.tree.presentation.viewmodel.VaultTreeViewModel

/**
 * The view models the vault workspace is drawn from, given together, one editor per pane ([editors]) among them, and
 * what every tool tab does with them, written once ([openNote], [noteRewritten], [isShown]).
 */
internal class WorkspaceViewModels(
    val graph: GraphViewModel,
    val query: QueryViewModel,
    val tasks: TasksViewModel,
    val study: StudyViewModel,
    val tree: VaultTreeViewModel,
    val workspace: WorkspaceViewModel,
    val editors: List<EditorViewModel>,
    val onSwitcher: (QuickSwitcherIntent) -> Unit,
    val onTagPicker: (TagPickerIntent) -> Unit,
    val onTemplatePicker: (TemplatePickerIntent) -> Unit,
    val documentFocus: DocumentFocus = DocumentFocus(),
    val onClipRequest: () -> Unit = {}
) {
    /** Opens [path] in a tab and sends [intent] to the editor of the pane that shows it. */
    fun openNote(path: RelativePath, intent: EditorIntent) {
        workspace.onIntent(intent = WorkspaceIntent.OnOpen(path = path))
        val pane = workspace.state.value.workspace.paneOpening(path = path)
        editors[pane].onIntent(intent = intent)
    }

    /** Every editor reads [path] again, which a tool rewrote from [original]. */
    fun noteRewritten(path: RelativePath, original: String?) {
        val rewritten = EditorIntent.OnNoteRewritten(path = path, original = original)
        editors.forEach { it.onIntent(intent = rewritten) }
    }

    /** Whether a pane has the tab of the tool at [tool] in front ([Workspace.GRAPH]…). */
    @Composable
    fun isShown(tool: RelativePath): Boolean {
        val tabs by workspace.state.collectAsState()
        return tabs.workspace.panes.any { it.activePath == tool }
    }
}
