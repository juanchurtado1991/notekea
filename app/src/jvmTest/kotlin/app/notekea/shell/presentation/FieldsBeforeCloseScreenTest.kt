package app.notekea.shell.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.viewModelScope
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.preferences.domain.FakePropertyPreferencesStore
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.platform.LocalWindowCloseGuard
import app.notekea.core.presentation.platform.WindowCloseGuard
import app.notekea.query.presentation.QueryContent
import app.notekea.query.presentation.model.QueryIntent
import app.notekea.query.presentation.model.QueryView
import app.notekea.query.presentation.viewmodel.QueryTestData
import app.notekea.query.presentation.viewmodel.queryViewModel
import app.notekea.settings.presentation.properties.PropertySettings
import app.notekea.settings.presentation.properties.PropertySettingsViewModel
import app.notekea.shell.presentation.tabs.FollowQueryBlocks
import kotlinx.coroutines.CompletableDeferred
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

/** What is typed in a field and not entered is on the disk before the window closes, however slow the disk is. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class FieldsBeforeCloseScreenTest {
    private val guard = WindowCloseGuard()

    // On the test's own thread, so nothing moves on the screen between a step and the next.
    @BeforeTest
    fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a value typed in a table's cell is in its note before the window closes`() = runComposeUiTest {
        val store = FakeNoteContentStore()
        store.texts[QueryTestData.DUNE] = "---\nrating: 5\n---\n"
        val disk = CompletableDeferred<Unit>()
        val query = queryViewModel(FakeAppDispatchers(Dispatchers.Unconfined), store)
        query.onIntent(QueryIntent.OnNotesChange(listOf(QueryTestData.note(QueryTestData.DUNE, "5"))))
        query.onIntent(QueryIntent.OnShownChange(true))
        query.onIntent(QueryIntent.OnViewChange(QueryView.TABLE))

        show {
            FollowQueryBlocks(query) {
                val state by query.state.collectAsState()
                QueryContent(state, query::onIntent, null)
            }
        }

        waitUntil(timeoutMillis = TIMEOUT) { !query.state.value.isLoading }
        type("5", "4")
        store.readGate = disk

        val isClosedEarly = closeWindow { disk.complete(Unit) }
        query.viewModelScope.cancel()

        assertEquals(
            false to "---\nrating: 4\n---\n",
            isClosedEarly to store.texts[QueryTestData.DUNE]
        )
    }

    @Test
    fun `tags typed in Settings are saved before the window closes`() = runComposeUiTest {
        val store = FakePropertyPreferencesStore(PropertyPreferences(setOf(KnownProperty.TAGS), listOf("inbox")))
        val settings = PropertySettingsViewModel(store)

        show {
            val state by settings.state.collectAsState()
            PropertySettings(state, settings::onIntent, null)
        }

        type("inbox", "ideas")
        store.gate.close()

        val isClosedEarly = closeWindow { store.gate.open() }
        settings.viewModelScope.cancel()
        assertEquals(false to listOf("ideas"), isClosedEarly to store.kept.value.tags)
    }

    private fun ComposeUiTest.show(content: @Composable () -> Unit) = setContent {
        NotekeaTheme(false) {
            CompositionLocalProvider(LocalWindowCloseGuard provides guard, content)
        }
    }

    private fun ComposeUiTest.type(from: String, to: String) {
        onNode(hasSetTextAction() and hasText(from)).run {
            performClick()
            performTextReplacement(to)
        }
    }

    /** Closes the window on a disk that waits for [free]; returns whether it closed without waiting for it. */
    private fun ComposeUiTest.closeWindow(free: () -> Unit): Boolean {
        val closing = CoroutineScope(Dispatchers.Main).async { guard.beforeClose() }
        waitForIdle()
        val isClosedEarly = closing.isCompleted
        free()
        waitUntil(timeoutMillis = TIMEOUT) { closing.isCompleted }
        return isClosedEarly
    }

    private companion object {
        const val TIMEOUT = 5_000L
    }
}
