package app.notekea.core.designsystem.components.fields

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.theme.NotekeaTheme
import java.awt.datatransfer.StringSelection
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
class NotekeaPromptFieldTest {
    private class Copied(private val text: String, clipboard: Clipboard) : Clipboard by clipboard {
        override suspend fun getClipEntry(): ClipEntry = ClipEntry(StringSelection(text))
    }

    @Test
    fun `what is pasted is told apart from what is typed before and after it`() = runComposeUiTest {
        var text by mutableStateOf("")
        val pasted = mutableListOf<String>()

        setContent {
            val copied = Copied("La masa\n\nlleva agua.", LocalClipboard.current)

            CompositionLocalProvider(LocalClipboard provides copied) {
                NotekeaTheme(false) {
                    NotekeaPromptField(
                        text,
                        { text = it },
                        FIELD,
                        "Send",
                        "Stop",
                        isRunning = false,
                        canSend = true,
                        onSend = {},
                        onStop = {},
                        onPaste = { pasted += it }
                    )
                }
            }
        }

        val field = onNodeWithContentDescription(FIELD)
        field.performClick()
        field.performTextInput("resume:\n\n")
        field.performSemanticsAction(SemanticsActions.PasteText)
        waitForIdle()
        field.performTextInput(" gracias")
        waitForIdle()

        assertEquals(
            listOf("resume:\n\nLa masa\n\nlleva agua. gracias", "La masa\n\nlleva agua."),
            listOf(text) + pasted
        )
    }

    private companion object {
        const val FIELD = "Ask"
    }
}
