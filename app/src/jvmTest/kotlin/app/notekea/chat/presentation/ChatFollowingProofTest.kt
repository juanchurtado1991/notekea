@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package app.notekea.chat.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.view.ChatMessages
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import java.io.File
import kotlinx.coroutines.launch
import kotlin.test.Test

class ChatFollowingProofTest {
    private val entry = ChatPreviewData.writing.copy(step = ChatStep.WRITING, sources = emptyList())

    private fun proof(line: String) = File(System.getenv("PROOF_LOG")).appendText(line + "\n")

    @Test
    fun repeated() = repeat(System.getenv("PROOF_TIMES").toInt()) { time ->
        runComposeUiTest {
            var answer by mutableStateOf("Start")
            var blanks = 0

            setContent {
                NotekeaTheme(false) {
                    Box(Modifier.size(320.dp)) {
                        ChatMessages(listOf(ChatPreviewData.answered, entry.copy(answer = answer)), {})
                    }
                }
            }

            waitForIdle()

            repeat(30) {
                answer += "\n\nParagraph $it of a long answer."
                waitForIdle()
                val drawn = onAllNodes(hasText("Paragraph", true)).fetchSemanticsNodes().size
                if (drawn == 0) blanks++
            }

            // The threads that parse Markdown are all at work on something else for a moment.
            val held = java.util.concurrent.CountDownLatch(1)
            val threads = Runtime.getRuntime().availableProcessors().coerceAtLeast(2)
            val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default)
            val isHeld = time % 2 == 1
            if (isHeld) repeat(threads) { scope.launch { held.await() } }
            Thread.sleep(50)
            answer += "\n\nThe last words."
            waitForIdle()
            val last = onNodeWithText("The last words.", true)
            val isThere = runCatching { last.isDisplayed() }.getOrDefault(false)
            val isInTree = onAllNodes(hasText("The last words.", true)).fetchSemanticsNodes().size
            val drawn = onAllNodes(hasText("Paragraph", true)).fetchSemanticsNodes().size
            val list = onAllNodes(hasText("Start", true)).fetchSemanticsNodes().size
            held.countDown()
            val later = runCatching { waitUntil(timeoutMillis = 5_000) { runCatching { last.isDisplayed() }.getOrDefault(false) } }.isSuccess
            val word = if (isThere) "ok" else "FAILED"
            proof("$word chat #$time held=$isHeld start=$list blanks=$blanks inTree=$isInTree paragraphs=$drawn shownWithin5s=$later")
        }
    }
}
