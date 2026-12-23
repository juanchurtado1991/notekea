package app.notekea.editor.presentation.view

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.domain.NoteStats
import app.notekea.editor.presentation.model.EditorHeaderData
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.noteinfo.NoteInfo
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The line under a note's title: words, reading time and tasks done when it has tasks; hovering it shows all of Note
 * info.
 */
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

            mainClock.advanceTimeBy(HOVER_MILLIS)
            val after = onAllNodesWithText("Reading time").fetchSemanticsNodes().size

            assertEquals(
                0 to 1,
                before to after
            )
        }

    @Test
    fun `a note without tasks leaves them out of the line`() = runComposeUiTest {
        val stats = NoteStats(10, 0, 0, 0, 0)
        showHeader(NoteInfo(stats))

        val shown = onAllNodesWithText("10 words · 1 min read").fetchSemanticsNodes().size

        val tasks = onAllNodesWithText(
            "tasks done",
            true
        ).fetchSemanticsNodes().size

        assertEquals(
            1 to 0,
            shown to tasks
        )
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
        const val HOVER_MILLIS = 1_500L
    }
}
