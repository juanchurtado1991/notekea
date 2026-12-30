package app.notekea.feature.vault.presentation.welcome

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.ui.SceneClock
import app.notekea.core.ui.UiThread
import app.notekea.core.ui.click
import app.notekea.core.ui.headlessScene
import app.notekea.feature.vault.domain.Vault
import kotlin.test.Test
import kotlin.test.assertEquals

class WelcomeRecentsScreenTest {
    private val clock = SceneClock()

    @Test
    fun `five recent vaults show and the list scrolls inside its card to the others`() {
        val intents = mutableListOf<WelcomeIntent>()

        val vaults = (1..RECENTS).map { index ->
            WelcomePreviewData.recentVaults.first().let {
                it.copy(Vault(PATH + index, NAME + index))
            }
        }

        UiThread.run {
            headlessScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    WelcomeContent(
                        WelcomePreviewData.state().copy(recentVaults = vaults),
                        { intents += it },
                        { _, _ -> }
                    )
                }
            }.use { scene ->
                clock.settle(scene)

                listOf(FIFTH_ROW, BELOW_CARD).forEach { click(scene, it) }

                scene.sendPointerEvent(
                    PointerEventType.Scroll,
                    FIFTH_ROW,
                    Offset(0f, SCROLL_TICKS)
                )

                clock.settle(scene)

                click(scene, FIFTH_ROW)
            }
        }

        assertEquals(
            listOf(PATH + 5, PATH + RECENTS),
            intents.filterIsInstance<WelcomeIntent.OnRecentVaultClick>().map { it.path }
        )
    }

    private fun click(scene: ImageComposeScene, position: Offset) = scene.click(position) { clock.settle(scene) }

    companion object {
        private const val HEIGHT = 760
        private const val NAME = "Vault "
        private const val PATH = "/home/user/Vault"
        private const val RECENTS = 7

        // A wheel tick scrolls a different distance on each system, so this is far more than the list holds.
        private const val SCROLL_TICKS = 100f
        private const val WIDTH = 1300
        private val BELOW_CARD = Offset(900f, 560f)
        private val FIFTH_ROW = Offset(900f, 495f)
    }
}
