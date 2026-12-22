package app.notekea.core.presentation.designsystem.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.platform.LocalPlatformConventions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** macOS's alert: stacked buttons, and Return chooses the safe one when the action destroys. */
@OptIn(ExperimentalTestApi::class)
class NotekeaConfirmDialogTest {
    @Test
    fun `a stacked destructive alert shows both buttons, and Return cancels`() = runComposeUiTest {
        val answers = mutableListOf<String>()

        setContent {
            val mac = PreviewPlatformConventions.linux.copy(OperatingSystem.MACOS)

            CompositionLocalProvider(LocalPlatformConventions provides mac) {
                NotekeaTheme(false) {
                    NotekeaConfirmDialog(
                        "Delete this note?",
                        "It moves to the trash.",
                        DELETE,
                        CANCEL,
                        { answers += DELETE },
                        { answers += CANCEL },
                        isDestructive = true
                    )
                }
            }
        }

        waitForIdle()
        val delete = onNodeWithText(DELETE).getUnclippedBoundsInRoot()
        val cancel = onNodeWithText(CANCEL).getUnclippedBoundsInRoot()
        assertTrue(delete.bottom <= cancel.top)
        onNodeWithText(text = CANCEL).performKeyInput { pressKey(Key.Enter) }
        waitForIdle()

        assertEquals(listOf(CANCEL), answers)
    }

    private companion object {
        const val CANCEL = "Cancel"
        const val DELETE = "Delete"
    }
}
