package app.notekea.core.presentation.designsystem.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import app.notekea.core.presentation.designsystem.components.markdown.LinkEditing
import app.notekea.core.presentation.designsystem.components.markdown.NotekeaMarkdown
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.CountDownLatch
import kotlin.test.Test
import kotlin.test.assertEquals

/** A drawn text that changes, as an answer being written does. */
@OptIn(ExperimentalTestApi::class)
class NotekeaMarkdownChangingTest {
    @Test
    fun `the text stays on screen while its change is read`() = runComposeUiTest {
        var content by mutableStateOf(FIRST)

        setContent {
            NotekeaTheme(false) { NotekeaMarkdown(content) }
        }

        whileBackgroundIsBusy {
            content = "$FIRST\n\n$SECOND"
            waitForIdle()
            onNodeWithText(FIRST).assertIsDisplayed()
        }

        waitUntilAtLeastOneExists(hasText(SECOND), WAIT_MILLIS)
        onNodeWithText(FIRST).assertIsDisplayed()
    }

    // A block of the editor may show the block that was there before: its clicks are not the new one's.
    @Test
    fun `a task or a link clicked before its change is read does nothing`() = runComposeUiTest {
        var content by mutableStateOf(TASK_AND_LINK)
        val clicks = mutableListOf<String>()

        setContent {
            NotekeaTheme(false) {
                NotekeaMarkdown(
                    content,
                    isSelectable = false,
                    onTaskClick = { index, count -> clicks += "task $index of $count" },
                    linkEditing = LinkEditing({ true }) { index, count -> clicks += "link $index of $count" },
                    isAsWritten = true
                )
            }
        }

        // The names of the box and the button are loaded in the background too, so they show once before it is busy.
        clickTaskAndLink(LINK)
        clicks.clear()

        whileBackgroundIsBusy {
            content = "- [ ] Another\n\n[another](https://example.org)"
            waitForIdle()
            clickTaskAndLink(LINK)
        }

        waitUntilAtLeastOneExists(hasText("another"), WAIT_MILLIS)
        val beforeRead = clicks.toList()
        clickTaskAndLink("another")

        assertEquals(
            emptyList<String>() to listOf("task 0 of 1", "link 0 of 1"),
            beforeRead to clicks.toList()
        )
    }

    private fun ComposeUiTest.clickTaskAndLink(link: String) {
        onNodeWithContentDescription("Task").performClick()
        onNodeWithText(link).performMouseInput { moveTo(Offset(LINK_X, centerY)) }
        onNodeWithContentDescription("Edit link").performClick()
    }

    /** Runs [block] with every thread that reads Markdown at work on something else. */
    private fun whileBackgroundIsBusy(block: () -> Unit) {
        val threads = Runtime.getRuntime().availableProcessors().coerceAtLeast(MIN_THREADS)
        val taken = CountDownLatch(threads)
        val released = CountDownLatch(1)
        val scope = CoroutineScope(Dispatchers.Default)

        repeat(threads) {
            scope.launch {
                taken.countDown()
                released.await()
            }
        }

        taken.await()

        try {
            block()
        } finally {
            released.countDown()
        }
    }

    private companion object {
        const val FIRST = "Rest the dough."
        const val LINK = "the recipe"
        const val LINK_X = 8f
        const val TASK_AND_LINK = "- [ ] Rest the dough\n\n[$LINK](https://example.com)"
        const val SECOND = "Then fry it."
        const val MIN_THREADS = 2
        const val WAIT_MILLIS = 10_000L
    }
}
