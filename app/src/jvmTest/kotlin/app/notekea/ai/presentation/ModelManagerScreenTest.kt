package app.notekea.ai.presentation

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.ai.domain.DeleteModelUseCase
import app.notekea.ai.domain.FakeActiveModelStore
import app.notekea.ai.domain.FakeHardwareProbe
import app.notekea.ai.domain.FakeModelCatalogSource
import app.notekea.ai.domain.FakeModelInstaller
import app.notekea.ai.domain.FakeModelStorage
import app.notekea.ai.domain.InstallProgress
import app.notekea.ai.domain.InstallSession
import app.notekea.ai.domain.ModelCatalogs
import app.notekea.ai.domain.ModelSize
import app.notekea.ai.domain.RecommendModelUseCase
import app.notekea.core.appearance.domain.FakeAppearanceStore
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.clickText
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.texts
import app.notekea.settings.presentation.SettingsDialog
import app.notekea.settings.presentation.appearance.AppearanceViewModel
import app.notekea.settings.presentation.help.SettingsHelpViewModel
import app.notekea.settings.presentation.testSettingsViewModels
import kotlinx.coroutines.flow.emptyFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Settings → AI model, rendered headless inside Settings: its section opens from the
 * list, the recommended size downloads, pauses and resumes, the other sizes unfold, and deleting asks first.
 */
@OptIn(InternalComposeUiApi::class)
class ModelManagerScreenTest {
    private val clock = SceneClock(8)
    private val storage = FakeModelStorage()
    private val activeModelStore = FakeActiveModelStore()
    private val installer = FakeModelInstaller()

    private fun viewModel() = ModelManagerViewModel(
        FakeModelCatalogSource(),
        FakeHardwareProbe(),
        storage,
        activeModelStore,
        installer,
        RecommendModelUseCase(),
        DeleteModelUseCase(
            storage,
            activeModelStore,
            FakeModelCatalogSource()
        ),
        PreviewPlatformConventions.linux
    )

    private fun render(check: (ImageComposeScene) -> Unit) {
        val viewModel = viewModel()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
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

            installer.current.value = InstallSession(
                ModelSize.STANDARD,
                InstallProgress.Downloading(0, 0)
            )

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

        assertEquals(
            listOf(ModelSize.STANDARD, ModelSize.STANDARD),
            installer.started
        )

        assertEquals(1, installer.pauses)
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

        assertEquals(
            listOf("standard.gguf", "reranker.gguf"),
            storage.deleted
        )

        assertEquals(null, activeModelStore.kept.value)
    }

    companion object {
        private const val DELETE = "Delete"
        private const val DOWNLOAD = "Download"
        private const val HEIGHT = 700
        private const val OTHER_SIZES = "Other sizes"
        private const val PAUSE = "Pause"
        private const val RESUME = "Resume"
        private const val SECTION = "AI model"
        private const val WIDTH = 1000
    }
}
