package app.notekea.ai.domain

import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
import app.notekea.core.llm.domain.ModelSize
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

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            modelChangesOf(models = models, installer = installer).collect {
                changes++
            }
        }

        val atStart = changes
        installer.current.value = session(InstallProgress.Verifying)
        installer.current.value = session(InstallProgress.Installed)
        val whileInstalling = changes
        installer.current.value = null
        models.save(ModelSize.STANDARD)

        assertEquals(
            listOf(0, 0, 2),
            listOf(atStart, whileInstalling, changes)
        )
    }

    private fun session(progress: InstallProgress) = InstallSession(
        ModelSize.STANDARD,
        progress
    )
}
