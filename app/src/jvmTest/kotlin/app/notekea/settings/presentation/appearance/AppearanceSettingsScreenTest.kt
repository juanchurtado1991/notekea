package app.notekea.settings.presentation.appearance

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.appearance.domain.Appearance
import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.appearance.domain.FakeAppearanceStore
import app.notekea.core.appearance.domain.ThemeMode
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.clickText
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.nodes
import app.notekea.settings.presentation.SettingsDialog
import app.notekea.settings.presentation.SettingsSection
import app.notekea.settings.presentation.help.SettingsHelpViewModel
import app.notekea.settings.presentation.testSettingsViewModels
import kotlinx.coroutines.flow.emptyFlow
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Settings → Appearance, rendered headless: a theme is chosen with a click and another with the
 * keyboard (its card focused, then Enter), and the mode with its segment; each choice is kept.
 */
@OptIn(InternalComposeUiApi::class)
class AppearanceSettingsScreenTest {
    private val clock = SceneClock(5)

    @Test
    fun `a theme is chosen with the mouse or the keyboard, and the mode with its segment`() {
        val store = FakeAppearanceStore()
        val kept = mutableListOf<Appearance>()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    SettingsDialog(
                        platformConventions = PreviewPlatformConventions.linux,
                        vaultPath = null,
                        onDismiss = {},
                        aiModelSection = { _, _ -> },
                        syncSection = { _, _ -> },
                        initialSection = SettingsSection.APPEARANCE,
                        viewModels = testSettingsViewModels(store)
                    )
                }
            }.use { scene ->
                clock.settle(scene)
                scene.clickText("Forest") { clock.settle(scene) }
                kept += store.kept

                focusCard(scene, "Paper")

                scene.sendKeyEvent(
                    KeyEvent(Key.Enter, KeyEventType.KeyDown)
                )

                scene.sendKeyEvent(
                    KeyEvent(Key.Enter, KeyEventType.KeyUp)
                )

                clock.settle(scene)
                kept += store.kept
                scene.clickText("Dark") { clock.settle(scene) }
                kept += store.kept
            }
        }

        assertEquals(
            listOf(
                Appearance(ColorTheme.FOREST),
                Appearance(ColorTheme.PAPER),
                Appearance(ColorTheme.PAPER, ThemeMode.DARK)
            ),
            kept
        )
    }

    /** Gives the keyboard to the card of the theme [name], as Tab would. */
    private fun focusCard(scene: ImageComposeScene, name: String) {
        val card = scene.nodes().first { node ->
            node.config.getOrNull(SemanticsProperties.Role) == Role.RadioButton &&
                name in textsUnder(node)
        }

        card.config[SemanticsActions.RequestFocus].action?.invoke()

        clock.settle(scene)
    }

    private fun textsUnder(node: SemanticsNode): List<String> = node.children.flatMap { child ->
        child
            .config
            .getOrNull(SemanticsProperties.Text)
            .orEmpty()
            .map { it.text } + textsUnder(child)
    }

    companion object {
        private const val HEIGHT = 700
        private const val WIDTH = 1000
    }
}
