package app.notekea.tree.presentation.view

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.Shortcut
import app.notekea.core.platform.domain.ShortcutKey
import app.notekea.core.platform.domain.ShortcutModifier
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.tree.presentation.model.TreePreviewData
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The Delete key of a Mac keyboard (Backspace) asks to delete the selected note in the list of notes, as
 * Cmd+Backspace does.
 */
@OptIn(InternalComposeUiApi::class)
class TreeDeleteKeyScreenTest {
    private val clock = SceneClock(5)

    @Test
    fun `on macOS backspace alone asks to delete the selected note, as cmd+backspace does`() {
        val intents = mutableListOf<VaultTreeIntent>()

        val macos = PreviewPlatformConventions.linux.copy(
            OperatingSystem.MACOS,
            deleteShortcut = Shortcut(
                ShortcutKey.BACKSPACE,
                setOf(ShortcutModifier.COMMAND)
            ),
            alternateDeleteShortcut = Shortcut(ShortcutKey.BACKSPACE, emptySet())
        )

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    TreeList(
                        TreePreviewData.state().copy(platformConventions = macos),
                        {
                            intents +=
                                it
                        }
                    )
                }
            }.use { scene ->
                clock.settle(scene)

                scene.sendKeyEvent(
                    KeyEvent(Key.Backspace, KeyEventType.KeyDown)
                )

                clock.settle(scene)
            }
        }

        val request = VaultTreeIntent.OnDeleteRequest()
        assertEquals(listOf<VaultTreeIntent>(request), intents)
    }

    companion object {
        private const val HEIGHT = 480
        private const val WIDTH = 320
    }
}
