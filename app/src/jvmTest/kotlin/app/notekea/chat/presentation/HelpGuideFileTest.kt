package app.notekea.chat.presentation

import app.notekea.chat.domain.replies.HelpGuide
import app.notekea.chat.presentation.viewmodel.HelpShortcuts
import app.notekea.core.platform.domain.FakeSystemEnvironment
import app.notekea.core.platform.domain.ResolvePlatformConventionsUseCase
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The guide shipped with the app (`files/guide/guide.md`): every shortcut it names exists, every topic has words to
 * be found by, and the questions people asked find the topic that answers them.
 */
class HelpGuideFileTest {
    private val text = File("src/commonMain/composeResources/files/guide/guide.md").readText()
    private val guide = HelpGuide.of(text)

    @Test
    fun `every shortcut the guide names is one of the app's, written as each system writes it`() {
        val (linux, macOs) = listOf("Linux", "Mac OS X").map { name ->
            val conventions = ResolvePlatformConventionsUseCase(
                FakeSystemEnvironment(
                    name,
                    "/home/ana"
                )
            ).invoke()

            HelpShortcuts.of(conventions)
        }

        // A `{name}` the app has no shortcut for is left as written.
        val unknown = Regex("\\{([a-zA-Z]+)\\}")
            .findAll(HelpGuide.filled(guide.topics.joinToString { it.text }, linux))
            .map { it.groupValues[1] }
            .toSet()

        assertEquals(
            emptySet<String>() to listOf("Ctrl+N", "⌘N"),
            unknown to listOf(linux, macOs).map {
                it["newNote"]
            }
        )
    }

    @Test
    fun `every topic has a title, words and text, and the titles differ`() {
        val incomplete = guide.topics.filter {
            it.words.isEmpty() ||
                it.text.isBlank() ||
                it.title.isBlank()
        }

        assertEquals(
            emptyList<String>() to guide.topics.size,
            incomplete.map { it.title } to guide.topics
                .map { it.title }
                .distinct()
                .size
        )
    }

    @Test
    fun `questions people ask find the topic that answers them`() {
        val asked = mapOf(
            "¿cómo creo una nota nueva?" to "Create a note",
            "how do I create a note?" to "Create a note",
            "que puedes hacer por mi?" to "What the chat can do",
            "how do I see my tasks?" to "Tasks",
            "¿cómo cambio el tema a modo oscuro?" to "Color theme and appearance",
            "how do I open today's note" to "Today's note",
            "¿cómo sincronizo mis notas con github?" to "Set up GitHub sync, step by step",
            "¿cómo cambio el idioma a español?" to "Settings: General",
            "how do I make the text size bigger?" to "Settings: Editor",
            "¿dónde cambio la carpeta de adjuntos?" to "Settings: Files",
            "what do I do with a conflict copy?" to "Settle a sync conflict",
            "¿puedo buscar en mis pdf?" to "Documents: PDF, Word, Excel and more",
            "how do I clip a web page?" to "Clip a web page",
            "¿cómo hago tarjetas de estudio?" to "Study cards",
            "guiame en como usar notekea" to "How to use Notekea: a first tour",
            "como creo un flowchart" to "Charts and flowcharts",
            "¿cómo enlazo dos notas?" to "Link notes"
        )

        assertEquals(
            asked.values.toList(),
            asked.keys.map { question ->
                guide.about(question).firstOrNull()?.title
            }
        )
    }
}
