package app.notekea.feature.ai.presentation.manager

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.appearance.domain.FakeAppearanceStore
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.FakeDownloadStorage
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.ui.SceneClock
import app.notekea.core.ui.UiThread
import app.notekea.core.ui.clickText
import app.notekea.core.ui.headlessScene
import app.notekea.core.ui.texts
import app.notekea.feature.ai.domain.FakeActiveModelStore
import app.notekea.feature.ai.domain.FakeHardwareProbe
import app.notekea.feature.ai.domain.FakeModelInstaller
import app.notekea.feature.ai.domain.Hardware
import app.notekea.feature.ai.domain.ModelCatalogs
import app.notekea.feature.settings.presentation.SettingsDialog
import app.notekea.feature.settings.presentation.testSettingsViewModels
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(InternalComposeUiApi::class)
class ModelManagerScreenTest {
    private val clock = SceneClock(8)
    private val storage = FakeDownloadStorage()
    private val activeModelStore = FakeActiveModelStore()
    private val installer = FakeModelInstaller()

    private val hardware = FakeHardwareProbe()

    private fun viewModel() = modelManagerViewModel(storage, activeModelStore, installer, hardware)

    private fun render(check: (ImageComposeScene) -> Unit) {
        val viewModel = viewModel()

        UiThread.run {
            headlessScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    SettingsDialog(
                        platformConventions = PreviewPlatformConventions.linux,
                        vaultPath = null,
                        onDismiss = {},
                        aiModelSection = { modifier, _ ->
                            ModelManagerScreen(modifier, viewModel = viewModel)
                        },
                        syncSection = { _, _ -> },
                        viewModels = testSettingsViewModels(FakeAppearanceStore())
                    )
                }
            }.use { scene ->
                clock.settle(scene)
                scene.clickText(SECTION) { clock.settle(scene) }
                check(scene)
            }
        }
    }

    @Test
    fun `the AI model section shows the recommended size, which downloads, pauses and resumes`() {
        val texts = mutableListOf<List<String>>()

        render { scene ->
            texts += scene.texts()
            scene.clickText(DOWNLOAD) { clock.settle(scene) }

            installer.current.value = InstallSession(ModelSize.STANDARD, InstallProgress.Downloading(0, 0))

            clock.settle(scene)
            texts += scene.texts()

            installer.current.value = InstallSession(
                ModelSize.STANDARD,
                InstallProgress.Downloading(
                    1_200_000_000,
                    3_000_000_000,
                    24_500_000
                )
            )

            clock.settle(scene)
            texts += scene.texts()
            scene.clickText(PAUSE) { clock.settle(scene) }

            installer.current.value = installer.current.value?.copy(isPaused = true)

            clock.settle(scene)
            scene.clickText(RESUME) { clock.settle(scene) }
        }

        assertTrue("Standard · Model standard" in texts[0] && "Recommended" in texts[0])
        assertTrue("Model 26b" !in texts[0].joinToString())
        assertTrue(texts[1].none { "0 MB" in it } && PAUSE !in texts[1])
        assertTrue("1.2 GB of 3.0 GB · 24.5 MB/s" in texts[2])

        assertEquals(listOf(ModelSize.STANDARD, ModelSize.STANDARD), installer.started)

        assertEquals(1, installer.pauses)
    }

    @Test
    fun `a download that failed can be tried again or given up`() {
        installer.current.value = InstallSession(ModelSize.STANDARD, InstallProgress.Failed(DownloadError.Network))

        render { scene ->
            scene.clickText(RETRY) { clock.settle(scene) }
            scene.clickText(CANCEL) { clock.settle(scene) }
        }

        assertEquals(listOf(ModelSize.STANDARD) to 1, installer.started to installer.cancels)
    }

    @Test
    fun `the other sizes unfold with what this computer lacks for them`() {
        var texts = emptyList<String>()

        render { scene ->
            scene.clickText(OTHER_SIZES) { clock.settle(scene) }
            texts = scene.texts()
        }

        assertTrue("Large · Model 26b" in texts && "Compact · Model compact" in texts)
        assertTrue("Needs 32 GB of memory; this computer has 16 GB." in texts)
    }

    @Test
    fun `a computer no size fits is told so, and is offered no download`() {
        hardware.hardware = Hardware(4, null)
        var texts = emptyList<String>()

        render { scene ->
            scene.clickText(OTHER_SIZES) { clock.settle(scene) }
            texts = scene.texts()
        }

        assertTrue(texts.any { "The chat needs 8 GB of memory and this computer has 4 GB" in it })
        assertTrue("Compact · Model compact" in texts)
        assertTrue(DOWNLOAD !in texts)
    }

    @Test
    fun `a computer with no graphics card is told the answers will be slow, one with it is not`() {
        val told = listOf(Hardware(16, null), Hardware(16, 8)).map { computer ->
            hardware.hardware = computer
            var texts = emptyList<String>()
            render { texts = it.texts() }
            texts.any { "answers will be slow" in it }
        }

        assertEquals(listOf(true, false), told)
    }

    @Test
    fun `deleting the model in use asks first, and only the confirmation deletes it`() {
        storage.installed += ModelCatalogs.medium.file.fileName
        activeModelStore.kept.value = ModelSize.STANDARD
        var asked = emptyList<String>()

        render { scene ->
            scene.clickText(DELETE) { clock.settle(scene) }
            asked = scene.texts()
            scene.clickText(DELETE, 1) { clock.settle(scene) }
        }

        assertTrue("Delete Standard?" in asked)

        assertEquals(listOf("standard.gguf", "reranker.gguf"), storage.deleted)

        assertEquals(null, activeModelStore.kept.value)
    }

    @Test
    fun `a model without its search part says so, and downloads it`() {
        storage.installed += ModelCatalogs.medium.file.fileName
        activeModelStore.kept.value = ModelSize.STANDARD
        var texts = emptyList<String>()

        render { scene ->
            texts = scene.texts()
            scene.clickText(DOWNLOAD) { clock.settle(scene) }
        }

        assertTrue(texts.any { it.startsWith("The part that searches your notes is missing") })
        assertEquals(listOf(ModelSize.STANDARD), installer.started)
    }

    companion object {
        private const val CANCEL = "Cancel"
        private const val DELETE = "Delete"
        private const val DOWNLOAD = "Download"
        private const val HEIGHT = 700
        private const val OTHER_SIZES = "Other sizes"
        private const val PAUSE = "Pause"
        private const val RESUME = "Resume"
        private const val RETRY = "Try again"
        private const val SECTION = "AI model"
        private const val WIDTH = 1000
    }
}
