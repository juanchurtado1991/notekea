package app.notekea.shell.presentation.follow

import app.notekea.ai.domain.FakeActiveModelStore
import app.notekea.ai.domain.FakeModelInstaller
import app.notekea.ai.domain.InstallProgress
import app.notekea.ai.domain.InstallSession
import app.notekea.ai.domain.ModelSize
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The chat looks at its model again when another is put in use, or an installation ends: never at the start. */
@OptIn(ExperimentalCoroutinesApi::class)
class ModelChangesTest {
    @Test
    fun `a model put in use and an installation ended are changes, its progress not`() = runTest {
        val models = FakeActiveModelStore()
        val installer = FakeModelInstaller()
        var changes = 0

        backgroundScope.launch(context = UnconfinedTestDispatcher(scheduler = testScheduler)) {
            modelChangesOf(models = models, installer = installer).collect {
                changes++
            }
        }

        val atStart = changes
        installer.current.value = session(progress = InstallProgress.Verifying)
        installer.current.value = session(progress = InstallProgress.Installed)
        val whileInstalling = changes
        installer.current.value = null
        models.save(size = ModelSize.STANDARD)

        assertEquals(
            expected = listOf(0, 0, 2),
            actual = listOf(atStart, whileInstalling, changes)
        )
    }

    private fun session(progress: InstallProgress) = InstallSession(
        size = ModelSize.STANDARD,
        progress = progress
    )
}
