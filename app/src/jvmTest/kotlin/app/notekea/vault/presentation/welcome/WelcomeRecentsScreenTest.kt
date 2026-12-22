package app.notekea.vault.presentation.welcome

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.vault.domain.Vault
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The welcome screen's recent vaults, rendered headless: five show, the sixth is not on screen
 * until the list is scrolled inside its card, where it can be opened.
 */
class WelcomeRecentsScreenTest {
    private val clock = SceneClock()

    @Test
    fun `five recent vaults show and the list scrolls inside its card to the others`() {
        val intents = mutableListOf<WelcomeIntent>()

        val vaults = (1..RECENTS).map { index ->
            WelcomePreviewData.recentVaults.first().let {
                it.copy(
                    Vault(
                        PATH + index,
                        NAME + index
                    )
                )
            }
        }

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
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

    private fun click(scene: ImageComposeScene, position: Offset) {
        scene.sendPointerEvent(PointerEventType.Move, position)
        scene.sendPointerEvent(PointerEventType.Press, position)
        scene.sendPointerEvent(PointerEventType.Release, position)
        clock.settle(scene)
    }

    companion object {
        private const val HEIGHT = 760
        private const val NAME = "Vault "
        private const val PATH = "/home/user/Vault"
        private const val RECENTS = 7

        // Far more than the list holds: a wheel tick scrolls a different distance on each system (CI runs all three).
        private const val SCROLL_TICKS = 100f
        private const val WIDTH = 1300
        private val BELOW_CARD = Offset(900f, 560f)
        private val FIFTH_ROW = Offset(900f, 495f)
    }
}
