package app.notekea.chat.presentation

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import androidx.compose.ui.unit.dp
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.view.ChatMessages
import app.notekea.chat.presentation.view.FollowNewest
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.test.Test

/** The chat follows the answer as it is written. */
@OptIn(ExperimentalTestApi::class)
class ChatFollowingTest {
    private val entry = ChatPreviewData.writing.copy(step = ChatStep.WRITING, sources = emptyList())

    @Test
    fun `the end of an answer far longer than the panel is in view as it is written`() = runComposeUiTest {
        var answer by mutableStateOf("Start")

        setContent {
            NotekeaTheme(false) {
                Box(Modifier.size(PANEL_DP.dp)) {
                    ChatMessages(
                        listOf(ChatPreviewData.answered, entry.copy(answer = answer)),
                        {}
                    )
                }
            }
        }

        waitForIdle()

        repeat(PARAGRAPHS) {
            answer += "\n\nParagraph $it of a long answer."
            waitForIdle()
        }

        answer += "\n\nThe last words."

        // The answer's Markdown is read on a background thread, which being idle does not wait for.
        waitUntilAtLeastOneExists(hasText("The last words.", true), WAIT_MILLIS)

        onNodeWithText("The last words.", true).assertIsDisplayed()
    }

    @Test
    fun `the chat follows again once the person who scrolled while it wrote is back at the end`() = runComposeUiTest {
        val list = LazyListState()
        var answer by mutableStateOf("Start")
        lateinit var scope: CoroutineScope

        setContent {
            scope = rememberCoroutineScope()

            Box(Modifier.size(PANEL_DP.dp)) {
                val entries = listOf(entry.copy(answer = answer))

                FollowNewest(list, entries)

                LazyColumn(state = list) {
                    items(
                        entries,
                        { it.id }
                    ) { shown ->
                        Column {
                            shown
                                .answer
                                .split("\n\n")
                                .forEach { Text(it) }
                        }
                    }
                }
            }
        }

        repeat(PARAGRAPHS) {
            answer += "\n\nParagraph $it of a long answer."
            waitForIdle()
        }

        personScrolls(
            list,
            scope,
            -UP_PX
        ) { answer += "\n\nWritten while the person reads." }

        personScrolls(list, scope, TO_THE_END)
        answer += "\n\nThe last words."
        waitForIdle()

        onNodeWithText("The last words.").assertIsDisplayed()
    }

    /** The person's own scroll by [pixels], held while [during] happens, as a hand on the wheel. */
    private fun ComposeUiTest.personScrolls(
        list: LazyListState,
        scope: CoroutineScope,
        pixels: Float,
        during: () -> Unit = {}
    ) {
        val hand = CompletableDeferred<Unit>()

        scope.launch {
            list.scroll(MutatePriority.UserInput) {
                scrollBy(pixels)
                hand.await()
            }
        }

        waitForIdle()
        during()
        waitForIdle()
        hand.complete(Unit)
        waitForIdle()
    }

    private companion object {
        const val PANEL_DP = 320
        const val PARAGRAPHS = 30
        const val UP_PX = 200f
        const val TO_THE_END = 1_000_000f
        const val WAIT_MILLIS = 10_000L
    }
}
