package app.notekea.sync.presentation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.platform.domain.DialogButtonOrder
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.platform.LocalPlatformConventions
import kotlin.test.Test
import kotlin.test.assertEquals

/** The buttons that end a dialog follow the platform: on Windows the primary button comes first. */
@OptIn(ExperimentalTestApi::class)
class ConflictDialogButtonsTest {
    @Test
    fun `Keep mine is the last button, and the first on Windows`() {
        assertEquals(
            listOf(
                listOf("Keep both", "Keep theirs", "Keep mine"),
                listOf("Keep mine", "Keep theirs", "Keep both")
            ),
            listOf(
                shown(DialogButtonOrder.CANCEL_THEN_PRIMARY),
                shown(DialogButtonOrder.PRIMARY_THEN_CANCEL)
            )
        )
    }

    private fun shown(buttonOrder: DialogButtonOrder): List<String> {
        var order = emptyList<String>()

        runComposeUiTest {
            setContent {
                val conventions = PreviewPlatformConventions.linux.copy(dialogButtonOrder = buttonOrder)

                CompositionLocalProvider(LocalPlatformConventions provides conventions) {
                    NotekeaTheme(false) {
                        ConflictDialog(
                            ConflictReview(
                                RelativePath("Plan.md"),
                                "Monday",
                                "Friday"
                            ),
                            {},
                            {}
                        )
                    }
                }
            }

            order = listOf("Keep both", "Keep theirs", "Keep mine").sortedBy {
                onNodeWithText(it).getBoundsInRoot().left
            }
        }

        return order
    }
}
