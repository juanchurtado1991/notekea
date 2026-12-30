package app.notekea.shell.presentation

import androidx.compose.ui.text.TextRange
import androidx.lifecycle.viewModelScope
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.file
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.editor.presentation.model.EditorEffect
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.viewmodel.EditorViewModel
import app.notekea.feature.editor.presentation.viewmodel.EditorViewModels
import app.notekea.feature.search.presentation.switcher.QuickSwitcherEffect
import app.notekea.shell.domain.EditorPane
import app.notekea.shell.domain.FakeWorkspaceStore
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.follow.connectionActions
import app.notekea.shell.presentation.follow.followSwitcherEffect
import app.notekea.shell.presentation.workspace.PaneEditors
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModel
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PaneEditorsTest : ViewModelTestBase() {
    private val fixture = EditorViewModels(testDispatcher)
    private val workspaces = FakeWorkspaceStore()
    private val editors by lazy {
        List(Workspace.MAX_PANES) { fixture.create() }
    }

    @BeforeTest
    fun setUp() {
        listOf(AREPAS, WELCOME).forEach { fixture.store.texts[it] = TEXT }
        listOf(AREPAS, WELCOME).forEach { fixture.scanner.addNote(file(it.value)) }
    }

    @Test
    fun `a mention opened in the other pane is selected there`() = runPanesTest { workspace ->
        val focused = collectFocus(editors[1])

        val actions = connectionActions(panes(workspace)) { setOf(AREPAS, WELCOME) }

        actions.onReveal(WELCOME, 2..5)
        runCurrent()

        assertEquals(
            Triple(
                1,
                TextRange(2, 6),
                1
            ),
            Triple(
                workspace.state.value.workspace.activePane,
                editors[1].buffer.selection,
                focused.size
            )
        )
    }

    @Test
    fun `a note chosen in the palette takes the keyboard in the pane that shows it`() = runPanesTest { workspace ->
        val focused = collectFocus(editors[1])

        followSwitcherEffect(
            QuickSwitcherEffect.OpenNote(WELCOME),
            {},
            panes(workspace),
            setOf(AREPAS, WELCOME)
        )

        runCurrent()

        assertEquals(1, focused.size)
    }

    @Test
    fun `a new note goes to the active pane`() = runPanesTest { workspace ->
        assertEquals(editors[0], panes(workspace).of(NEW))
    }

    private fun panes(workspace: WorkspaceViewModel) = PaneEditors(workspace, editors)

    private fun TestScope.collectFocus(editor: EditorViewModel): List<EditorEffect> {
        val effects = mutableListOf<EditorEffect>()

        backgroundScope.launch {
            editor.effects.collect {
                if (it == EditorEffect.FocusText) effects += it
            }
        }

        runCurrent()

        return effects
    }

    private fun runPanesTest(body: suspend TestScope.(WorkspaceViewModel) -> Unit) = runTest(testDispatcher) {
        workspaces.workspaces[VAULT] = Workspace(
            listOf(EditorPane(listOf(AREPAS), 0), EditorPane(listOf(WELCOME), 0)),
            0
        )

        val workspace = workspace()
        editors[0].onIntent(EditorIntent.OnOpen(AREPAS))
        editors[1].onIntent(EditorIntent.OnOpen(WELCOME))
        runCurrent()

        try {
            body(workspace)
        } finally {
            editors.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun TestScope.workspace(): WorkspaceViewModel {
        val viewModel = workspaceViewModel(testDispatcher, workspaces)
        viewModel.onIntent(WorkspaceIntent.OnTreeChange(treeOf(listOf(AREPAS, WELCOME)), true))
        runCurrent()

        return viewModel
    }

    companion object {
        private const val TEXT = "Some body text"
        private val AREPAS = RelativePath("Arepas.md")
        private val NEW = RelativePath("New.md")
        private val WELCOME = RelativePath("Welcome.md")
    }
}
