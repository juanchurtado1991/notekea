package app.notekea.chat.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.finish.Remembering
import app.notekea.chat.domain.sources.FoundSource
import app.notekea.chat.domain.sources.SourcePage
import app.notekea.chat.domain.sources.SourceTrust
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.web.domain.WebResult
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What a box of the chat ticks is written beside it and ticks it too (the second look of 2026-12-28: it was said to
 * screen readers alone, and the sources showed their site with no title).
 */
@OptIn(ExperimentalTestApi::class)
class ChatTickedTextTest {
    private val told = mutableListOf<ChatIntent>()

    private fun ComposeUiTest.show(content: @Composable () -> Unit) = setContent { NotekeaTheme(false) { content() } }

    @Test
    fun `a source found shows its page's title`() = runComposeUiTest {
        val source = FoundSource(WebResult(TITLE, ADDRESS, ""), SourceTrust.Trust.NEW)
        show { ChatFoundSources(ChatPreviewData.answered.copy(foundSources = listOf(source)), told::add) }

        onNodeWithText(TITLE).performClick()
        assertEquals(listOf<ChatIntent>(ChatIntent.OnSourceToggle(ChatPreviewData.answered.id, ADDRESS)), told)
    }

    @Test
    fun `a page of the vault's sites shows what it is about`() = runComposeUiTest {
        val entry = ChatPreviewData.answered.copy(
            outcome = TurnOutcome.NOT_FOUND,
            sites = listOf("garten.example"),
            sitePages = listOf(SourcePage(ADDRESS, TITLE, "Quellen.md"))
        )
        show { ChatNotFound(entry, told::add) }

        onNodeWithText(TITLE).performClick()
        assertEquals(listOf<ChatIntent>(ChatIntent.OnSitePageToggle(entry.id, ADDRESS)), told)
    }

    @Test
    fun `the question of which note says that it can be remembered`() = runComposeUiTest {
        val remembering = Remembering("Laura", listOf(RelativePath("People/Laura Castro.md")))
        show { ChatAskedOptions(listOf("Laura Castro"), {}, {}, emptyMap(), remembering) }

        onNodeWithText("Remember for next time").assertExists()
    }

    private companion object {
        const val TITLE = "Tomaten unter Glas gießen"
        const val ADDRESS = "https://garten.example/tomaten"
    }
}
