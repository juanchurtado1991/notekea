package app.notekea.core.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.designsystem.components.fields.NotekeaPropertyField
import app.notekea.core.designsystem.components.fields.NotekeaTitleField
import app.notekea.core.designsystem.platform.LocalWindowCloseGuard
import app.notekea.core.designsystem.platform.WindowCloseGuard
import app.notekea.core.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class OutsideChangeFieldsTest {
    private var value by mutableStateOf("Arepas")
    private val saved = mutableListOf<String>()

    @Test
    fun `what is being typed in a property stays when its value changes from outside`() = typedStays {
        NotekeaPropertyField(value, ::save)
    }

    @Test
    fun `what is being typed in the title stays when the note is renamed from outside`() = typedStays {
        NotekeaTitleField(value, ::save, "Title")
    }

    @Test
    fun `a property nobody is typing in follows its value, also after a change of one's own`() = follows {
        NotekeaPropertyField(value, ::save)
    }

    @Test
    fun `a title nobody is typing in follows the note's name, also after a change of one's own`() = follows {
        NotekeaTitleField(value, ::save, "Title")
    }

    @Test
    fun `a character typed in a property and taken back does not write over a change from outside`() = takenBack {
        NotekeaPropertyField(value, ::save)
    }

    @Test
    fun `a character typed in the title and taken back does not write over a change from outside`() = takenBack {
        NotekeaTitleField(value, ::save, "Title")
    }

    @Test
    fun `a title asked to save as the note is renamed from outside does not take the new name back`() = askedToSave {
        NotekeaTitleField(value, ::save, "Title")
    }

    @Test
    fun `a property asked to save as its value changes from outside does not write over it`() = askedToSave {
        NotekeaPropertyField(value, ::save)
    }

    @Test
    fun `a property focused again before its own change comes back follows what comes after`() = runComposeUiTest {
        show { NotekeaPropertyField(value, { saved += it }) }
        field().requestFocus()
        field().performTextReplacement("Pancakes")
        field().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        field().requestFocus()
        runOnIdle { value = "Pancakes" }
        waitForIdle()
        runOnIdle { value = "From outside" }
        waitForIdle()
        field().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()

        field().assertTextEquals("From outside")
        assertEquals(listOf("Pancakes"), saved)
    }

    @Test
    fun `a title that loses the focus as the note is renamed does not take the old name back`() =
        leftAsItChanges { NotekeaTitleField(value, ::save, "Title") }

    @Test
    fun `a property that loses the focus as its value changes does not take the old one back`() =
        leftAsItChanges { NotekeaPropertyField(value, ::save) }

    private fun leftAsItChanges(content: @Composable () -> Unit) = runComposeUiTest {
        show {
            val focusManager = LocalFocusManager.current
            content()
            val isRenamed = value != "Arepas"
            SideEffect { if (isRenamed) focusManager.clearFocus() }
        }
        field().requestFocus()
        runOnIdle { value = "From outside" }
        waitForIdle()

        field().assertTextEquals("From outside")
        assertEquals(emptyList(), saved)
    }

    private fun takenBack(content: @Composable () -> Unit) = runComposeUiTest {
        show(content)
        field().requestFocus()
        field().performTextReplacement("Arepas!")
        field().performTextReplacement("Arepas")
        runOnIdle { value = "From outside" }
        waitForIdle()
        field().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()

        field().assertTextEquals("From outside")
        assertEquals(emptyList(), saved)
    }

    // As the editor does: the change and the question to the fields come in the same frame.
    private fun askedToSave(content: @Composable () -> Unit) = runComposeUiTest {
        val guard = WindowCloseGuard()

        show {
            LaunchedEffect(value) { guard.beforeClose() }
            CompositionLocalProvider(LocalWindowCloseGuard provides guard, content)
        }

        field().requestFocus()
        field().performTextReplacement("Arepas!")
        field().performTextReplacement("Arepas")
        runOnIdle { value = "From outside" }
        waitForIdle()

        field().assertTextEquals("From outside")
        assertEquals(emptyList(), saved)
    }

    private fun typedStays(content: @Composable () -> Unit) = runComposeUiTest {
        show(content)
        field().requestFocus()
        field().performTextReplacement("Pancakes")
        runOnIdle { value = "From outside" }
        waitForIdle()
        field().assertTextEquals("Pancakes")
        field().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()

        assertEquals(listOf("Pancakes"), saved)
    }

    private fun follows(content: @Composable () -> Unit) = runComposeUiTest {
        show(content)
        field().requestFocus()
        runOnIdle { value = "Focused only" }
        waitForIdle()
        field().assertTextEquals("Focused only")
        field().performTextReplacement("Pancakes")
        field().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        runOnIdle { value = "From outside" }
        waitForIdle()
        field().assertTextEquals("From outside")
    }

    private fun ComposeUiTest.show(content: @Composable () -> Unit) = setContent {
        NotekeaTheme(false) { Column { content() } }
    }

    private fun ComposeUiTest.field() = onNode(hasSetTextAction())

    private fun save(text: String) {
        saved += text
        value = text
    }
}
