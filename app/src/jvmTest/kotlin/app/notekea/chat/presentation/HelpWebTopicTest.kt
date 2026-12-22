package app.notekea.chat.presentation

import app.notekea.chat.domain.replies.HelpGuide
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Asked whether the chat can search the web, the guide says it can. */
class HelpWebTopicTest {
    private val guide = HelpGuide.of(File(GUIDE).readText())

    @Test
    fun `asked whether the chat searches the web, the guide's topics say it does`() {
        val found = guide.about("ok podes hacer busquedas en internet?")

        assertTrue(
            found.any {
                "searches the web when" in it.text || it.title == "Search the web"
            }
        )
    }

    private companion object {
        const val GUIDE = "src/commonMain/composeResources/files/guide/guide.md"
    }
}
