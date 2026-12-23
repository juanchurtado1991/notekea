package app.notekea.editor.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.viewModelScope
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.platform.LocalWindowCloseGuard
import app.notekea.core.presentation.platform.WindowCloseGuard
import app.notekea.editor.presentation.outline.OutlineFocus
import app.notekea.editor.presentation.view.EditorPaneTools
import app.notekea.editor.presentation.viewmodel.EditorViewModels
import app.notekea.shell.presentation.follow.FollowEditors
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What is half typed in a note's title or in one of its properties is that note's, however the note is left. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class EditorDraftsScreenTest {
    private val fixture = EditorViewModels(Dispatchers.Unconfined)
    private val viewModel by lazy { fixture.create() }
    private val guard = WindowCloseGuard()
    private val told = mutableListOf<VaultTreeIntent>()
    private var path by mutableStateOf<RelativePath?>(AREPAS)

    // On the test's own thread, so nothing moves on the screen between a step and the next.
    @BeforeTest
    fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun editorTest(test: ComposeUiTest.() -> Unit) = runComposeUiTest {
        fixture.putOnDisk(AREPAS, NOTE)
        fixture.putOnDisk(CACHAPAS, NOTE)

        fixture.operations.onMove = { from, to ->
            fixture.store.texts[to] = fixture.store.texts.getValue(from)
        }

        setContent {
            NotekeaTheme(false) {
                CompositionLocalProvider(LocalWindowCloseGuard provides guard) {
                    FollowEditors(listOf(viewModel)) { told += it }
                    path?.let { Editor(it) }
                }
            }
        }

        waitUntilShown(AREPAS)

        try {
            test()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Composable
    private fun Editor(note: RelativePath) = EditorScreen(
        note,
        viewModel,
        PreviewPlatformConventions.linux,
        CALLBACKS,
        EditorPaneTools(),
        OutlineFocus(),
        {}
    )

    @Test
    fun `a title typed and not entered renames the note when the window closes`() = editorTest {
        typeTitle()
        closeWindow()
        assertEquals(RENAMED, fixture.operations.moves.toList())
    }

    @Test
    fun `a property typed and not entered is written when the window closes`() = editorTest {
        typeCourse()
        closeWindow()
        assertEquals(EDITED, fixture.store.texts[AREPAS])
    }

    @Test
    fun `a title typed and not entered renames its own note when another opens, and the next is left alone`() =
        editorTest {
            typeTitle()
            path = CACHAPAS
            waitUntilShown(CACHAPAS)
            onNode(hasSetTextAction() and hasText("Cachapas")).assertIsNotFocused()
            assertEquals(RENAMED, fixture.operations.moves.toList())
        }

    @Test
    fun `a property typed and not entered is written in its own note when another with the same value opens`() =
        editorTest {
            typeCourse()
            path = CACHAPAS
            waitUntilShown(CACHAPAS)
            onAllNodes(isPopup()).assertCountEquals(0)

            assertEquals(
                EDITED to NOTE,
                fixture.store.texts[AREPAS] to fixture.store.texts[CACHAPAS]
            )
        }

    @Test
    fun `the tree is told of a rename made as the pane stops showing a note`() = editorTest {
        typeTitle()
        path = null
        waitUntil(timeoutMillis = TIMEOUT) { told.isNotEmpty() }

        assertEquals(
            listOf<VaultTreeIntent>(VaultTreeIntent.OnEntryRenamed(AREPAS, REINA)),
            told
        )
    }

    @Test
    fun `the window closing asks for text no disk took, with its note in the pane or out of it`() = editorTest {
        fixture.store.refused += AREPAS
        fixture.operations.failure = NotesError.OperationFailed(AREPAS.value)
        fixture.drafts.isFull = true
        viewModel.buffer.edit { append("Typed") }
        val isKeptShown = closeWindow()
        path = null
        waitForIdle()

        assertEquals(false to false, isKeptShown to closeWindow())
    }

    private fun ComposeUiTest.typeTitle() {
        onNodeWithContentDescription("Note title").run {
            performClick()
            performTextReplacement("Reina")
        }
    }

    private fun ComposeUiTest.typeCourse() {
        onNodeWithText("course").performClick()

        onNode(hasSetTextAction() and hasText("Tested")).run {
            performClick()
            performTextReplacement("Dinner")
        }
    }

    /** Whether everything was kept. */
    private fun ComposeUiTest.closeWindow(): Boolean {
        val closing = CoroutineScope(Dispatchers.Main).async { guard.beforeClose() }
        waitUntil(timeoutMillis = TIMEOUT) { closing.isCompleted }
        return closing.getCompleted()
    }

    private fun ComposeUiTest.waitUntilShown(note: RelativePath) {
        waitUntil(timeoutMillis = TIMEOUT) {
            viewModel.state.value.run { notePath == note && !isLoading }
        }

        waitForIdle()
    }

    private companion object {
        const val NOTE = "---\ncourse: Tested\n---\n# Text\n"
        const val EDITED = "---\ncourse: Dinner\n---\n# Text\n"
        const val TIMEOUT = 5_000L
        val AREPAS = RelativePath("Arepas.md")
        val CACHAPAS = RelativePath("Cachapas.md")
        val REINA = RelativePath("Reina.md")
        val RENAMED = listOf(AREPAS to REINA)
        val CALLBACKS = EditorCallbacks(
            onClosed = {},
            onOpenLink = {},
            onOpenFile = {},
            onSearchTag = {},
            onRequestNoteLink = {},
            onRequestTag = {},
            onRequestTemplate = {},
            onPropertySettings = {},
            onBookmarkToggle = {},
            onDayStep = {},
            onRevealFolder = {},
            onBeforeOpen = {}
        )
    }
}
