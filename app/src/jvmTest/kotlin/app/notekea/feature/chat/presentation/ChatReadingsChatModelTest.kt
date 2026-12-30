package app.notekea.feature.chat.presentation

import app.notekea.chat.eval.EvalModels
import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.llm.domain.ModelSize
import app.notekea.feature.ai.data.LlamaLlmEngine
import app.notekea.feature.ai.domain.ModelSetup
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.replies.HelpGuide
import app.notekea.feature.chat.domain.replies.HelpTopicReader
import app.notekea.feature.chat.domain.sources.CountryPrompt
import app.notekea.feature.chat.domain.sources.CountryReader
import app.notekea.feature.chat.domain.sources.CountryReading
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue

/**
 * Run by hand: `./gradlew :app:chatModelTest -PchatModels=<folder> -PchatSize=<size> --tests
 * "*ChatReadingsChatModelTest"`.
 */
class ChatReadingsChatModelTest {
    private val folder = Path.of(System.getProperty("notekea.chat.models").orEmpty())
    private val size = ModelSize.fromId(System.getProperty("notekea.chat.size")) ?: ModelSize.COMPACT

    private val dispatchers = object : AppDispatchers {
        override val main = Dispatchers.Default
        override val default = Dispatchers.Default
        override val io = Dispatchers.IO
    }

    private var engine: LlamaLlmEngine? = null

    @AfterTest
    fun tearDown() {
        engine?.close()
    }

    @Test
    fun `a question finds the topic of the guide that answers it, in any language`() = runBlocking {
        val guide = HelpGuide.of(File("src/commonMain/composeResources/files/guide/guide.md").readText())
        val reader = HelpTopicReader(engine(), GhostModelJson())

        val missed = TOPICS.mapNotNull { (question, titles) ->
            val found = reader.topicsOf(question, guide)?.map { it.title }
            if (found.orEmpty().any { it in titles }) null else question to found
        }

        assertEquals(emptyList(), missed)
    }

    @Test
    fun `a text's country is read in any language, and none from a word or a person called like one`() = runBlocking {
        val reader = CountryReader(engine(), GhostModelJson())

        val missed = COUNTRIES.mapNotNull { (text, code) ->
            val found = when (val reading = reader.of(text)) {
                is CountryReading.In -> reading.place.code
                CountryReading.Anywhere -> CountryPrompt.ANY
                CountryReading.NotSaid, CountryReading.Unread -> null
            }

            if (found == code) null else text to found
        }

        assertEquals(emptyList(), missed)
    }

    private fun engine(): LlamaLlmEngine {
        val model = folder.resolve(EvalModels.FILES.getValue(size))
        val reranker = folder.resolve(EvalModels.RERANKER_FILE)
        assumeTrue(Files.isRegularFile(model) && Files.isRegularFile(reranker))

        val setup = ModelSetup(
            size,
            model.toString(),
            reranker.toString(),
            1,
            ModelSetup.CONTEXT_TOKENS,
            System.getProperty("notekea.chat.gpu") != "false"
        )

        return LlamaLlmEngine(
            setupSource = { Outcome.Success(setup) },
            nativeFolder = Files.createTempDirectory("notekea-natives").toString(),
            dispatchers = dispatchers
        ).also { engine = it }
    }

    private companion object {
        const val SEARCH_THE_WEB = "Search the web"
        const val SYNC =
            "Set up GitHub sync, step by step: the same notes on two computers, and where the token is kept"
        const val LANGUAGE = "Settings, General: the app's language and what shows at startup"
        const val ATTACHMENTS = "Settings, Files: the folders of attachments, daily notes and templates"

        val TOPICS = listOf(
            "¿cómo creo una nota nueva?" to listOf("Create a note"),
            "how do I create a note?" to listOf("Create a note"),
            "wie lege ich eine neue Notiz an?" to listOf("Create a note"),
            "que puedes hacer por mi?" to listOf("What the chat can do"),
            "qu'est-ce que tu sais faire ?" to listOf("What the chat can do"),
            "how do I see my tasks?" to listOf("Tasks"),
            "wo sehe ich meine Aufgaben?" to listOf("Tasks"),
            "¿cómo cambio el tema a modo oscuro?" to listOf("Color theme and appearance: light, dark, less motion"),
            "comment passer en mode sombre ?" to listOf("Color theme and appearance: light, dark, less motion"),
            "how do I open today's note" to listOf("Today's note"),
            "¿cómo sincronizo mis notas con github?" to listOf(SYNC),
            "wie synchronisiere ich meine Notizen mit GitHub?" to listOf(SYNC),
            "¿cómo cambio el idioma a español?" to listOf(LANGUAGE),
            "comment mettre l'application en français ?" to listOf(LANGUAGE),
            "how do I make the text size bigger?" to listOf("Settings, Editor: text size and line width"),
            "¿dónde cambio la carpeta de adjuntos?" to listOf(ATTACHMENTS),
            "what do I do with a conflict copy?" to listOf("Settle a sync conflict"),
            "¿puedo buscar en mis pdf?" to listOf("Documents: PDF, Word, Excel and more"),
            "how do I clip a web page?" to listOf("Clip a web page"),
            "¿cómo hago tarjetas de estudio?" to listOf("Study cards"),
            "wie mache ich Karteikarten zum Lernen?" to listOf("Study cards"),
            "guiame en como usar notekea" to listOf("How to use Notekea: a first tour"),
            "como creo un flowchart" to listOf("Charts and flowcharts"),
            "¿cómo enlazo dos notas?" to listOf("Link notes"),
            "comment relier deux notes ?" to listOf("Link notes"),
            "ok podes hacer busquedas en internet?" to listOf(SEARCH_THE_WEB, "What the chat can do"),
            "kannst du im Internet suchen?" to listOf(SEARCH_THE_WEB, "What the chat can do")
        )

        val COUNTRIES = listOf(
            "where can I buy a French press in Mexico?" to "MX",
            "where can I buy a French press?" to null,
            "wo bekomme ich eine Espressokanne in Österreich?" to "AT",
            "où acheter une cafetière à Bruxelles ?" to "BE",
            "¿dónde compro una cafetera en España?" to "ES",
            "una salsa de chile para el chile relleno" to null,
            "usa la web para ver el precio del café en Colombia" to "CO",
            "precio en EE. UU." to "US",
            "I live in Edinburgh, Scotland, UK. I work as a university librarian." to "GB",
            "Vivo en Armenia, Quindío, Colombia." to "CO",
            "where can I buy a turkey for Thanksgiving?" to null,
            "what does Jordan want for his birthday?" to null,
            "I live in Amman, Jordan" to "JO",
            "can they deliver to us by Friday?" to null,
            "invite Ana, Chad and Georgia to the dinner" to null,
            "I live in Tbilisi, Georgia" to "GE",
            "Vivo en Santa Fe, Nuevo México" to "US",
            "I am a retired teacher from Bristol, England.\nI live in Lisbon since March 2025." to "PT",
            "Which country shall I search in? Jordan please" to "JO",
            "¿En qué país busco? Chile." to "CL",
            "Which country shall I search in? by the sea" to null,
            "In welchem Land soll ich suchen? Schweiz" to "CH",
            "wo kann ich Zement kaufen" to null,
            "¿En qué país busco? me da igual" to CountryPrompt.ANY,
            "¿En qué país busco? cualquiera" to CountryPrompt.ANY,
            "Which country shall I search in? online" to CountryPrompt.ANY,
            "Dans quel pays ? peu importe" to CountryPrompt.ANY,
            "Which country shall I search in? Kosovo" to "XK"
        )
    }
}
