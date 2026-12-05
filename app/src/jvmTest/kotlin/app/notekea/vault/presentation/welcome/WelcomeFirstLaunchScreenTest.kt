package app.notekea.vault.presentation.welcome

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.descriptions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.texts
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * With no recent vault, the welcome screen lists what Notekea is under its actions and shows a sample note beside
 * them; once there are recent vaults, those take the place of both.
 */
class WelcomeFirstLaunchScreenTest {
    private val clock = SceneClock()

    @Test
    fun `a first launch shows what Notekea is and a sample note, recent vaults show in their place`() {
        val shown = listOf(emptyList(), WelcomePreviewData.recentVaults).map { recents ->
            var seen = emptyList<Boolean>()

            UiThread.run {
                ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(density = 1f)) {
                    NotekeaTheme(darkTheme = false) {
                        WelcomeContent(
                            state = WelcomePreviewData.state().copy(recentVaults = recents),
                            onIntent = {},
                            openedVaultContent = { _, _ -> }
                        )
                    }
                }.use { scene ->
                    clock.settle(scene = scene)
                    seen = listOf(FEATURE in scene.texts(), SAMPLE in scene.descriptions())
                }
            }

            seen
        }

        assertEquals(
            expected = listOf(listOf(true, true), listOf(false, false)),
            actual = shown
        )
    }

    private companion object {
        const val FEATURE = "Works with Obsidian"
        const val HEIGHT = 760
        const val SAMPLE = "How a note looks in Notekea"
        const val WIDTH = 1300
    }
}
