package app.notekea.feature.editor.presentation.view

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.editor.domain.note.NoteStats
import app.notekea.feature.editor.presentation.model.EditorHeaderData
import app.notekea.feature.editor.presentation.model.EditorPreviewData
import app.notekea.feature.editor.presentation.noteinfo.NoteInfo
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class NoteMetaLineScreenTest {
    @Test
    fun `the line says the words, the reading time and the tasks done, and hovering shows Note info`() =
        runComposeUiTest {
            val stats = EditorPreviewData.info.stats!!
            showHeader(EditorPreviewData.info)

            val line = "${stats.words} words · ${stats.readingMinutes} min read · " +
                "${stats.doneTasks} of ${stats.tasks} tasks done"

            val before = onAllNodesWithText("Reading time").fetchSemanticsNodes().size

            onNodeWithText(text = line, substring = true).performMouseInput {
                moveTo(center)
            }

            // Shown for a while of real time only, so it is waited for and not a time.
            waitUntilAtLeastOneExists(hasText("Reading time"), WAIT_MILLIS)
            val after = onAllNodesWithText("Reading time").fetchSemanticsNodes().size

            assertEquals(0 to 1, before to after)
        }

    @Test
    fun `a note without tasks leaves them out of the line`() = runComposeUiTest {
        val stats = NoteStats(10, 0, 0, 0, 0)
        showHeader(NoteInfo(stats))

        val shown = onAllNodesWithText("10 words · 1 min read").fetchSemanticsNodes().size

        val tasks = onAllNodesWithText("tasks done", true).fetchSemanticsNodes().size

        assertEquals(1 to 0, shown to tasks)
    }

    @Test
    fun `what is under the line stays where it is as the line is read`() = runComposeUiTest {
        var info by mutableStateOf(NoteInfo())
        showHeader { info }
        val top = { onNodeWithText("Add property").fetchSemanticsNode().boundsInRoot.top }
        val before = top()
        info = EditorPreviewData.info
        waitForIdle()

        assertEquals(before, top())
    }

    private fun ComposeUiTest.showHeader(info: NoteInfo) = showHeader { info }

    private fun ComposeUiTest.showHeader(info: () -> NoteInfo) {
        setContent {
            NotekeaTheme(false) {
                Column {
                    EditorHeader(
                        EditorPreviewData.state().copy(info = info(), properties = EditorPreviewData.typedProperties),
                        EditorHeaderData(null),
                        EditorPreviewData.platformConventions,
                        {}
                    )
                }
            }
        }
    }

    private companion object {
        const val WAIT_MILLIS = 5_000L
    }
}
