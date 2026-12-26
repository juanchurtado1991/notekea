package app.notekea.core.presentation.designsystem.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import app.notekea.core.presentation.designsystem.components.markdown.NotekeaMarkdown
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.CountDownLatch
import kotlin.test.Test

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
        const val SECOND = "Then fry it."
        const val MIN_THREADS = 2
        const val WAIT_MILLIS = 10_000L
    }
}
