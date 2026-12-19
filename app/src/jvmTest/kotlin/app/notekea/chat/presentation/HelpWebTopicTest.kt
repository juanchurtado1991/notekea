package app.notekea.chat.presentation

import app.notekea.chat.domain.replies.HelpGuide
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The developer's use of 2026-12-10: "ok podes hacer busquedas en internet?" was answered that the chat cannot. No
 * topic matched, and the one on what the chat can do left the web out. Asked so, the guide tells it does.
 */
class HelpWebTopicTest {
    private val guide = HelpGuide.of(markdown = File(GUIDE).readText())

    @Test
    fun `asked whether the chat searches the web, the guide's topics say it does`() {
        val found = guide.about(question = "ok podes hacer busquedas en internet?")

        assertTrue(
            actual = found.any {
                "searches the web when" in it.text || it.title == "Search the web"
            }
        )
    }

    private companion object {
        const val GUIDE = "src/commonMain/composeResources/files/guide/guide.md"
    }
}
