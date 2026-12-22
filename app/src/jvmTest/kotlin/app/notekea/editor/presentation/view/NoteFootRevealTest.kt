package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.model.EditorState
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note scrolled to its foot when the chat shows its connections ([FootReveal]). */
@OptIn(ExperimentalTestApi::class)
class NoteFootRevealTest {
    // Review: a wheel turned during the scroll cancelled it, and with it every request after.
    @Test
    fun `a scroll the person interrupts does not stop the next one`() = runTest {
        val foot = FootReveal()
        var scrolls = 0

        backgroundScope.launch {
            foot.onReveal {
                scrolls++
                if (scrolls == 1) throw CancellationException("The person scrolled")
            }
        }

        repeat(2) {
            foot.reveal()
            testScheduler.runCurrent()
        }

        assertEquals(2, scrolls)
    }

    // Review: a note just opened has no connections yet, so the page stopped above where they come.
    @Test
    fun `connections found after the note is asked for its foot are scrolled to`() = runComposeUiTest {
        val foot = FootReveal()
        var isFound by mutableStateOf(false)

        setContent {
            NotekeaTheme(false) {
                EditorContent(
                    EditorState(RelativePath("Recipes/Arepas.md")),
                    TextFieldState(BODY),
                    PreviewPlatformConventions.linux,
                    {},
                    footer = NoteFooter { page ->
                        if (isFound) {
                            item {
                                page { Text(CONNECTION) }
                            }
                        }
                    },
                    foot = foot
                )
            }
        }

        waitForIdle()
        runOnIdle { foot.reveal() }
        mainClock.advanceTimeBy(SEARCH_MILLIS)
        isFound = true
        waitForIdle()
        onNodeWithText(CONNECTION).assertIsDisplayed()
    }

    private companion object {
        const val CONNECTION = "Weekly menu"
        const val PARAGRAPHS = 80
        const val SEARCH_MILLIS = 300L

        val BODY = (1..PARAGRAPHS).joinToString("\n\n") { "Knead the dough, step $it." }
    }
}
