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
import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.designsystem.platform.LocalWindowCloseGuard
import app.notekea.core.designsystem.platform.WindowCloseGuard
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.properties.FakePropertyPreferencesStore
import app.notekea.core.notes.domain.properties.PropertyPreferences
import app.notekea.feature.query.presentation.QueryContent
import app.notekea.feature.query.presentation.model.QueryIntent
import app.notekea.feature.query.presentation.model.QueryView
import app.notekea.feature.query.presentation.viewmodel.QueryTestData
import app.notekea.feature.query.presentation.viewmodel.queryViewModel
import app.notekea.feature.settings.presentation.properties.PropertySettings
import app.notekea.feature.settings.presentation.properties.PropertySettingsViewModel
import app.notekea.shell.presentation.tabs.FollowQueryBlocks
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class FieldsBeforeCloseScreenTest {
    private val guard = WindowCloseGuard()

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

        assertEquals(false to "---\nrating: 4\n---\n", isClosedEarly to store.texts[QueryTestData.DUNE])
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
