package app.notekea.core.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.appearance.domain.FakeAppearanceStore
import app.notekea.core.logging.domain.FakeLogStore
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.platform.domain.FakeSystemEnvironment
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.settings.domain.GetDiagnosticsUseCase
import app.notekea.settings.presentation.SettingsDialog
import app.notekea.settings.presentation.about.AboutDialog
import app.notekea.settings.presentation.about.AboutViewModel
import app.notekea.settings.presentation.appearance.AppearanceViewModel
import app.notekea.settings.presentation.help.SettingsHelpViewModel
import app.notekea.settings.presentation.testSettingsViewModels
import kotlinx.coroutines.flow.emptyFlow
import kotlin.test.Test
import kotlin.test.assertEquals

/** About and Settings over the window, rendered headless: each closes with its ✕. */
class AboutAndSettingsScreenTest {
    private val clock = SceneClock()

    @Test
    fun `About and Settings close with their close buttons`() {
        var dismissed = 0

        UiThread.run {
            listOf<Pair<Offset, @Composable () -> Unit>>(
                ABOUT_CLOSE to {
                    AboutDialog(
                        PreviewPlatformConventions.linux,
                        {
                            dismissed++
                        },
                        aboutViewModel()
                    )
                },
                SETTINGS_CLOSE to {
                    SettingsDialog(
                        platformConventions = PreviewPlatformConventions.linux,
                        vaultPath = null,
                        onDismiss = {
                            dismissed++
                        },
                        aiModelSection = { _, _ -> },
                        syncSection = { _, _ -> },
                        viewModels = testSettingsViewModels(FakeAppearanceStore())
                    )
                }
            ).forEach { (close, dialog) ->
                ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                    NotekeaTheme(false) { dialog() }
                }.use { scene ->
                    clock.settle(scene)
                    scene.sendPointerEvent(PointerEventType.Move, close)
                    scene.sendPointerEvent(PointerEventType.Press, close)
                    scene.sendPointerEvent(PointerEventType.Release, close)
                    clock.settle(scene)
                }
            }
        }

        assertEquals(2, dismissed)
    }

    private fun aboutViewModel() = AboutViewModel(
        GetDiagnosticsUseCase(
            FakeSystemEnvironment(
                "Linux",
                "/home/ana"
            ),
            FakeLogStore()
        ),
        FakeTextClipboard()
    )

    companion object {
        private const val HEIGHT = 640
        private const val WIDTH = 1000
        private val ABOUT_CLOSE = Offset(852f, 98f)
        private val SETTINGS_CLOSE = Offset(857f, 62f)
    }
}
