package app.notekea.shell.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.platform.data.PropertiesFileSettingsFactory
import app.notekea.shell.domain.Workspace
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

@OptIn(kotlin.io.path.ExperimentalPathApi::class)
class WorkspaceOnDiskTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(testDispatcher)
    private val appData = createTempDirectory(TEMP_PREFIX)

    @AfterTest
    fun tearDown() {
        appData.deleteRecursively()
    }

    @Test
    fun `the tabs and the split of one run are back in the next`() = runTest(testDispatcher) {
        val workspace = listOf(
            "Recipes/Café con leche.md",
            "Journal/2026-10-21.md",
            "attachments",
            "Notes with spaces.md"
        ).map { RelativePath(it) }
            .fold(Workspace.EMPTY) { it, path -> it.open(path) }
            .splitRight()

        store().write(VAULT, workspace)

        assertEquals(workspace, store().read(VAULT))
    }

    private fun store(): SettingsWorkspaceStore = SettingsWorkspaceStore(
        PropertiesFileSettingsFactory(appData.toString()).create(),
        dispatchers
    )

    companion object {
        private const val TEMP_PREFIX = "notekea-workspace"
        private const val VAULT = "/home/ana/Personal Notes"
    }
}
