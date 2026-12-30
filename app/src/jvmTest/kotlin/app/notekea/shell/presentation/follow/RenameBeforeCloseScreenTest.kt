package app.notekea.shell.presentation.follow

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.platform.BeforeWindowClose
import app.notekea.core.designsystem.platform.LocalWindowCloseGuard
import app.notekea.core.designsystem.platform.WindowCloseGuard
import app.notekea.feature.tree.domain.tree.FakeTreePreferencesStore
import app.notekea.feature.tree.domain.tree.TreePreferencesStore
import app.notekea.feature.tree.presentation.model.VaultTreeIntent
import app.notekea.shell.domain.FakeWorkspaceStore
import app.notekea.shell.domain.WorkspaceStore
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import kotlin.io.path.createDirectories
import kotlin.io.path.moveTo
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class RenameBeforeCloseScreenTest {
    private val guard = WindowCloseGuard()
    private val tabs = FakeWorkspaceStore()
    private val preferences = FakeTreePreferencesStore()

    private val app = VaultViewModels(Dispatchers.Unconfined) {
        single<WorkspaceStore> { tabs }
        single<TreePreferencesStore> { preferences }
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @AfterTest
    fun tearDown() {
        app.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `the tab of a note the close renames is saved under its new name`() = runComposeUiTest {
        app.vault.createDirectories()
        app.vault.resolve(OLD.value).writeText("Rice")
        val all = app.workspace()

        setContent {
            val state by all.tree.state.collectAsState()

            CompositionLocalProvider(LocalWindowCloseGuard provides guard) {
                FollowTree(state, all)

                // As the editors' guard, which registers after the tree's and so runs first.
                BeforeWindowClose {
                    app.vault.resolve(OLD.value).moveTo(app.vault.resolve(NEW.value))
                    all.tree.onIntent(VaultTreeIntent.OnEntryRenamed(OLD, NEW))
                }
            }
        }

        waitUntil(timeoutMillis = TIMEOUT) { OLD in all.workspace.state.value.tree.notes }
        all.workspace.onIntent(WorkspaceIntent.OnOpen(OLD))
        waitUntil(timeoutMillis = TIMEOUT) { savedTab() == OLD }
        preferences.gate.close()
        tabs.gate.close()

        val closing = CoroutineScope(Dispatchers.Main).async { guard.beforeClose() }
        waitUntil(timeoutMillis = TIMEOUT) { all.workspace.state.value.workspace.activePath == NEW }
        preferences.gate.open()
        waitForIdle()
        val isClosedEarly = closing.isCompleted
        tabs.gate.open()
        waitUntil(timeoutMillis = TIMEOUT) { closing.isCompleted }

        assertEquals(false to NEW, isClosedEarly to savedTab())
    }

    private fun savedTab(): RelativePath? = tabs.workspaces.values
        .singleOrNull()
        ?.activePath

    private companion object {
        const val TIMEOUT = 5_000L
        val OLD = RelativePath("Rice.md")
        val NEW = RelativePath("Rice and beans.md")
    }
}
