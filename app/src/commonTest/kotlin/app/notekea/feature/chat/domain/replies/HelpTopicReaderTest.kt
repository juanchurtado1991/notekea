package app.notekea.feature.chat.domain.replies

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.feature.chat.data.GhostModelJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class HelpTopicReaderTest {
    private val engine = FakeLlmEngine()
    private val guide = HelpGuide.of("# A tour\nPress keys.\n\n# Tags\ntry: tag …\nType #.\n\n# Tasks\nType - [ ].")

    private suspend fun titlesOf(reply: String): List<String>? {
        engine.reply = { reply }

        return HelpTopicReader(engine, GhostModelJson())
            .topicsOf("wie finde ich meine Aufgaben?", guide)
            ?.map { it.title }
    }

    @Test
    fun `the topics are those the model numbers, the closest first, none for 0, and unknown when it says none`() =
        runTest {
            assertEquals(
                listOf(listOf("Tasks", "Tags"), emptyList(), null),
                listOf(
                    titlesOf("""{"topics":["3","2","3"]}"""),
                    titlesOf("""{"topics":["0"]}"""),
                    titlesOf("I cannot say")
                )
            )
        }

    @Test
    fun `every topic is offered by its number and title`() = runTest {
        titlesOf("""{"topics":["1"]}""")
        val asked = engine.generated.single()

        assertEquals(true, "1: A tour\n2: Tags\n3: Tasks" in asked.first().text)
    }

    @Test
    fun `a guide with no topic asks nothing`() = runTest {
        val found = HelpTopicReader(engine, GhostModelJson()).topicsOf("how do I tag?", HelpGuide(emptyList()))
        assertEquals(emptyList<HelpTopic>() to 0, found to engine.generated.size)
    }
}
