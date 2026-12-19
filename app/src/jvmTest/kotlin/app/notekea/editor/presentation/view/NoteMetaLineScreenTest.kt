package app.notekea.editor.presentation.view

import androidx.compose.foundation.layout.Column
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
 * The line under a note's title, which holds Note info since 2026-12-18: words, reading time and tasks done when it
 * has tasks; hovering it shows all of Note info.
 */
@OptIn(ExperimentalTestApi::class)
class NoteMetaLineScreenTest {
    @Test
    fun `the line says the words, the reading time and the tasks done, and hovering shows Note info`() =
        runComposeUiTest {
            val stats = EditorPreviewData.info.stats!!
            showHeader(info = EditorPreviewData.info)

            val line = "${stats.words} words · ${stats.readingMinutes} min read · " +
                "${stats.doneTasks} of ${stats.tasks} tasks done"

            val before = onAllNodesWithText(text = "Reading time").fetchSemanticsNodes().size

            onNodeWithText(text = line, substring = true).performMouseInput {
                moveTo(position = center)
            }

            mainClock.advanceTimeBy(milliseconds = HOVER_MILLIS)
            val after = onAllNodesWithText(text = "Reading time").fetchSemanticsNodes().size

            assertEquals(
                expected = 0 to 1,
                actual = before to after
            )
        }

    @Test
    fun `a note without tasks leaves them out of the line`() = runComposeUiTest {
        val stats = NoteStats(words = 10, links = 0, tags = 0, tasks = 0, doneTasks = 0)
        showHeader(info = NoteInfo(stats = stats))

        val shown = onAllNodesWithText(text = "10 words · 1 min read").fetchSemanticsNodes().size

        val tasks = onAllNodesWithText(
            text = "tasks done",
            substring = true
        ).fetchSemanticsNodes().size

        assertEquals(
            expected = 1 to 0,
            actual = shown to tasks
        )
    }

    private fun ComposeUiTest.showHeader(info: NoteInfo) {
        setContent {
            NotekeaTheme(darkTheme = false) {
                Column {
                    EditorHeader(
                        state = EditorPreviewData.state().copy(info = info),
                        header = EditorHeaderData(dayNeighbors = null),
                        platformConventions = EditorPreviewData.platformConventions,
                        onIntent = {}
                    )
                }
            }
        }
    }

    private companion object {
        const val HOVER_MILLIS = 1_500L
    }
}
