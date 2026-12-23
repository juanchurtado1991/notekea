package app.notekea.core.presentation.platform

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewModelScope
import app.notekea.core.domain.Outcome
import app.notekea.core.platform.domain.LinkOpener
import app.notekea.core.platform.domain.LinkProblem
import app.notekea.core.presentation.designsystem.components.markdown.NotekeaMarkdown
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A link clicked anywhere in the window goes through the one opener, and one it refuses is said. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class LinkOpeningTest {
    private val asked = mutableListOf<String>()

    private val viewModel by lazy {
        LinkOpeningViewModel(
            object : LinkOpener {
                override suspend fun open(address: String): Outcome<Unit, LinkProblem> {
                    asked += address
                    return if (address == GOOD) Outcome.Success(Unit) else Outcome.Failure(LinkProblem.FAILED)
                }
            }
        )
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a link in a dialog that cannot be opened is said over it, until another opens`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                LinkOpening(viewModel) {
                    Dialog(onDismissRequest = {}) { NotekeaMarkdown("[broken]($BAD)\n\n[whole]($GOOD)") }
                }
            }
        }

        onNodeWithText("broken").performClick()
        waitForIdle()
        onNodeWithText(REFUSED, substring = true).assertExists()
        onNodeWithText("whole").performClick()
        waitForIdle()
        onAllNodes(hasText(REFUSED, substring = true)).assertCountEquals(0)
        viewModel.viewModelScope.cancel()

        assertEquals(listOf(BAD, GOOD), asked)
    }

    @Test
    fun `an address of an unknown app is shown whole over a dialog, and opens with a yes only`() = runComposeUiTest {
        setContent {
            NotekeaTheme(false) {
                LinkOpening(viewModel) {
                    Dialog(onDismissRequest = {}) { NotekeaMarkdown("[my invoice]($UNKNOWN)") }
                }
            }
        }

        onNodeWithText("my invoice").performClick()
        waitForIdle()
        onNodeWithText(UNKNOWN, substring = true).assertExists()
        onNodeWithText(CANCEL).assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onAllNodes(hasText(UNKNOWN, substring = true)).assertCountEquals(0)
        val openedUnasked = asked.toList()

        onNodeWithText("my invoice").performClick()
        waitForIdle()
        onNodeWithText(OPEN).performClick()
        waitForIdle()
        viewModel.viewModelScope.cancel()

        assertEquals(emptyList<String>() to listOf(UNKNOWN), openedUnasked to asked)
    }

    private companion object {
        const val CANCEL = "Cancel"
        const val OPEN = "Open"
        const val UNKNOWN = "search:query=setup&location=host"

        const val BAD = "https://a.com/50%"
        const val GOOD = "https://a.com/"
        const val REFUSED = "could not be opened"
    }
}
