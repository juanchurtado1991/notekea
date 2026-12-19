package app.notekea.chat.presentation.view

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The sources under an answer: one button each, its number and its place alike opening the passage. */
@OptIn(ExperimentalTestApi::class)
class ChatSourcesTest {
    @Test
    fun `each source is one button, opened from its number as from its place`() = runComposeUiTest {
        val opened = mutableListOf<AnswerSource>()
        val sources = ChatPreviewData.sources

        setContent {
            NotekeaTheme(darkTheme = false) {
                ChatSources(
                    sources = sources,
                    pages = emptyList(),
                    onSourceClick = { opened += it }
                )
            }
        }

        val buttons = onAllNodes(matcher = hasClickAction(), useUnmergedTree = true)
            .fetchSemanticsNodes()

        onNodeWithText(text = STEPS_PLACE).performClick()
        onNodeWithText(text = "1", useUnmergedTree = true).performClick()

        assertEquals(
            expected = sources.size to listOf(sources[1], sources[0]),
            actual = buttons.size to opened.toList()
        )
    }

    // The developer, 2026-12-07: a note's name was given a page's address. The notes and the pages read are listed
    // apart, each group named.
    @Test
    fun `the notes and the web pages an answer is from are listed apart`() = runComposeUiTest {
        setContent {
            NotekeaTheme(darkTheme = false) {
                ChatSources(
                    sources = ChatPreviewData.sources,
                    pages = listOf(
                        ReadPage(address = "https://ghost.dev/start", text = "Getting started")
                    ),
                    onSourceClick = {}
                )
            }
        }

        listOf("From your notes", "From the web", "Getting started · ghost.dev").forEach {
            onNodeWithText(text = it).assertExists()
        }
    }

    private companion object {
        const val STEPS_PLACE = "Arepas › Steps"
    }
}
