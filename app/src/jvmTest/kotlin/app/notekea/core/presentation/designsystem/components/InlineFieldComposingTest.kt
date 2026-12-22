package app.notekea.core.presentation.designsystem.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.input.EditCommand
import androidx.compose.ui.text.input.SetComposingTextCommand
import app.notekea.core.presentation.designsystem.components.fields.NotekeaInlineTextField
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlinx.coroutines.awaitCancellation
import kotlin.test.Test
import kotlin.test.assertEquals

/** A name typed with an input method (pinyin, a dead key): the letters being composed are replaced, not added to. */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
class InlineFieldComposingTest {
    private var value by mutableStateOf("")
    private var request: PlatformTextInputMethodRequest? = null

    @Test
    fun `the letters composed so far are replaced by the next ones`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                InterceptPlatformTextInput({ started, _ ->
                    request = started
                    awaitCancellation()
                }) {
                    NotekeaInlineTextField(value, { value = it }, {}, {})
                }
            }
        }

        waitUntil { request != null }

        listOf("n", "ni", "\u4F60").forEach { composed ->
            runOnIdle { edit(SetComposingTextCommand(composed, 1)) }
            waitForIdle()
        }

        assertEquals("\u4F60", value)
    }

    private fun edit(command: EditCommand) = request?.onEditCommand?.invoke(listOf(command))
}
