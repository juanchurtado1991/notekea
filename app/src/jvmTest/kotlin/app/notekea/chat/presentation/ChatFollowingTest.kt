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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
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

/** The chat follows the answer as it is written (the developer's smoke of 2026-11-13: it stayed where it was). */
@OptIn(ExperimentalTestApi::class)
class ChatFollowingTest {
    private val entry = ChatPreviewData.writing.copy(step = ChatStep.WRITING, sources = emptyList())

    @Test
    fun `the end of an answer far longer than the panel is in view as it is written`() =
        runComposeUiTest {
            var answer by mutableStateOf(value = "Start")

            setContent {
                NotekeaTheme(darkTheme = false) {
                    Box(modifier = Modifier.size(size = PANEL_DP.dp)) {
                        ChatMessages(
                            entries = listOf(ChatPreviewData.answered, entry.copy(answer = answer)),
                            isSmall = false,
                            onIntent = {}
                        )
                    }
                }
            }

            waitForIdle()

            repeat(times = PARAGRAPHS) {
                answer += "\n\nParagraph $it of a long answer."
                waitForIdle()
            }

            answer += "\n\nThe last words."
            waitForIdle()

            onNodeWithText(text = "The last words.", substring = true).assertIsDisplayed()
        }

    @Test
    fun `the chat follows again once the person who scrolled while it wrote is back at the end`() =
        runComposeUiTest {
            val list = LazyListState()
            var answer by mutableStateOf(value = "Start")
            lateinit var scope: CoroutineScope

            setContent {
                scope = rememberCoroutineScope()

                Box(modifier = Modifier.size(size = PANEL_DP.dp)) {
                    val entries = listOf(entry.copy(answer = answer))

                    FollowNewest(list = list, entries = entries)

                    LazyColumn(state = list) {
                        items(
                            items = entries,
                            key = { it.id }
                        ) { shown ->
                            Column {
                                shown
                                    .answer
                                    .split("\n\n")
                                    .forEach { Text(text = it) }
                            }
                        }
                    }
                }
            }

            repeat(times = PARAGRAPHS) {
                answer += "\n\nParagraph $it of a long answer."
                waitForIdle()
            }

            personScrolls(
                list = list,
                scope = scope,
                pixels = -UP_PX
            ) { answer += "\n\nWritten while the person reads." }

            personScrolls(list = list, scope = scope, pixels = TO_THE_END)
            answer += "\n\nThe last words."
            waitForIdle()

            onNodeWithText(text = "The last words.").assertIsDisplayed()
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
            list.scroll(scrollPriority = MutatePriority.UserInput) {
                scrollBy(pixels = pixels)
                hand.await()
            }
        }

        waitForIdle()
        during()
        waitForIdle()
        hand.complete(value = Unit)
        waitForIdle()
    }

    private companion object {
        const val PANEL_DP = 320
        const val PARAGRAPHS = 30
        const val UP_PX = 200f
        const val TO_THE_END = 1_000_000f
    }
}
