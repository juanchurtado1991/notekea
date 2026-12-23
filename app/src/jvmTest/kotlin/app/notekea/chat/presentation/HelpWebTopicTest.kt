package app.notekea.chat.presentation

import app.notekea.chat.domain.replies.HelpGuide
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Asked whether the chat can search the web, the guide says it can. */
class HelpWebTopicTest {
    private val guide = HelpGuide.of(File(GUIDE).readText())

    @Test
    fun `asked whether the chat searches the web, the guide's topic says it does`() {
        val topic = guide.topics.first { it.title == "What the chat can do" }

        assertTrue("searches the web when" in topic.text)
    }

    private companion object {
        const val GUIDE = "src/commonMain/composeResources/files/guide/guide.md"
    }
}
