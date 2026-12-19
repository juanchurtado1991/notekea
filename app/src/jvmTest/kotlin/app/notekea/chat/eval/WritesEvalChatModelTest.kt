package app.notekea.chat.eval

import app.notekea.ai.data.LlamaLlmEngine
import app.notekea.ai.domain.ModelSetup
import app.notekea.ai.domain.ModelSize
import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.understand.RequestReader
import app.notekea.chat.domain.understand.Writes
import app.notekea.chat.domain.understand.Writes.IN_A_NOTE
import app.notekea.chat.domain.understand.Writes.NEW_NOTE
import app.notekea.chat.domain.understand.Writes.NOTHING
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.junit.Assume.assumeTrue
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * What the one reading of a request says it asks written, in six languages: a list of verbs knew two, and only the
 * verbs it held (the developer, 2026-12-16). Seconds, with no loop. Report: `build/reports/writes-<size>.md`.
 */
class WritesEvalChatModelTest {
    private val folder = Path.of(System.getProperty(MODELS_PROPERTY).orEmpty())
    private val size = ModelSize.fromId(id = System.getProperty(SIZE_PROPERTY)) ?: ModelSize.COMPACT

    private val setup = ModelSetup(
        size = size,
        modelPath = folder.resolve(EvalModels.FILES.getValue(size)).toString(),
        rerankerPath = folder.resolve(EvalModels.RERANKER_FILE).toString(),
        slots = SLOTS,
        contextTokens = ModelSetup.CONTEXT_TOKENS,
        onGpu = true
    )

    private val engine = LlamaLlmEngine(
        setupSource = { Outcome.Success(value = setup) },
        nativeFolder = Files.createTempDirectory("notekea-natives").toString(),
        dispatchers = JvmAppDispatchers()
    )

    private val reader = RequestReader(llmEngine = engine, modelJson = GhostModelJson())

    @AfterTest
    fun tearDown() {
        engine.close()
    }

    @Test
    fun `a request is read for what it asks written`() = runBlocking {
        assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)))

        val slots = Semaphore(permits = SLOTS)

        val said = coroutineScope {
            ASKED
                .map { (task, expected) ->
                    async {
                        slots.withPermit { Triple(task, expected, reader.of(task = task)?.writes) }
                    }
                }
                .awaitAll()
        }

        val right = said.count { (_, expected, writes) -> writes == expected }

        val lines = said.map { (task, expected, writes) ->
            "- ${if (writes == expected) "right" else "WRONG"}: $writes, expected $expected: $task"
        }

        val report = "$right of ${said.size} said right\n\n" + lines.joinToString(separator = "\n")

        File("build/reports/writes-${size.id}.md").run {
            parentFile.mkdirs()
            writeText(text = report)
        }

        println(report)
    }

    private companion object {
        const val MODELS_PROPERTY = "notekea.chat.models"
        const val SIZE_PROPERTY = "notekea.chat.size"
        const val SLOTS = 4
        private fun on(request: String, next: String): String = "$request${PastedText.GOES_ON}$next"

        const val PAGE = "https://en.wikipedia.org/wiki/Bushel"

        val ASKED = listOf(
            "research basil pruning and draft a note about it" to NEW_NOTE,
            "look up ramen online and create a page for it" to NEW_NOTE,
            "make detailed notes of $PAGE" to NEW_NOTE,
            "save $PAGE as a note" to NEW_NOTE,
            "investiga cómo hacer compost en casa y hazme una nota con las fuentes" to NEW_NOTE,
            "busca la mejor tierra para helechos y apúntamelo" to NEW_NOTE,
            "cherche comment tailler le basilic et fais-moi une note" to NEW_NOTE,
            "pesquisa receitas de pão e guarda numa nota nova" to NEW_NOTE,
            "such im Internet nach Wanderwegen und schreib mir eine Notiz" to NEW_NOTE,
            "look up what to see in Lisbon and add it to my Lisbon trip note" to IN_A_NOTE,
            "find three good books on statistics and add them to my reading list" to IN_A_NOTE,
            "averigua cuántas páginas tiene dune y ponlo en su nota" to IN_A_NOTE,
            "add what $PAGE says to the garden plan" to IN_A_NOTE,
            "cherche le prix du train et ajoute-le à ma note de voyage" to IN_A_NOTE,
            "cerca gli orari del museo e aggiungili alla nota Viaggio a Roma" to IN_A_NOTE,
            "such den Preis und trag ihn in meine Budget-Notiz ein" to IN_A_NOTE,
            "search the web for how to keep basil from flowering" to NOTHING,
            "how to add a column in excel, look it up online" to NOTHING,
            "busca en internet lo que dice mi nota de sueño sobre el sueño REM" to NOTHING,
            "check online whether the hotels in my Lisbon trip note have good reviews" to NOTHING,
            "search for good laptops and put them in a table" to NOTHING,
            "what does $PAGE say about its history?" to NOTHING,
            "delete the note that links to $PAGE" to NOTHING,
            "cherche sur internet comment faire du levain" to NOTHING,
            "pesquisa na internet quanto custa um bilhete para Faro" to NOTHING,
            "was kostet ein Flug nach Rom? schau im Internet nach" to NOTHING,

            // From the third web suite, its held-out twin and their reviews: the topic's own verbs ask nothing kept.
            "look it up online: how do you clean quartz countertops" to NOTHING,
            "search online the best way to write a cover letter" to NOTHING,
            "busca en internet cómo guardar semillas" to NOTHING,
            "busca en internet como podar tomates y escribeme un resumen corto" to NOTHING,
            "look up tomato varieties and put them in a table" to NOTHING,
            "garden plan in one line pls" to NOTHING,
            "resúmeme todas las notas de reuniones" to NOTHING,
            "research pomodoro online and make me a note" to NEW_NOTE,
            "busca en internet cómo podar albahaca y guárdalo" to NEW_NOTE,
            "resume las reuniones en una nota" to NEW_NOTE,
            "make a summary note of my meetings" to NEW_NOTE,
            "lee $PAGE y pásalo a una nota" to NEW_NOTE,
            "look up things to do in Sintra and add them to my trip" to IN_A_NOTE,
            "busca en internet cómo podar y actualiza mi plan de jardín" to IN_A_NOTE,
            "rewrite the garden plan in one line" to IN_A_NOTE,
            "incluye un resumen en dos frases al inicio del plan del jardín" to IN_A_NOTE,

            // A task's own words name another change.
            "Add pay the property tax to Finances" to IN_A_NOTE,
            "añade revisar las etiquetas del archivo a Finances" to IN_A_NOTE,
            "add move the couch to my Home note" to IN_A_NOTE,
            "add the tag couch to Home" to NOTHING,

            // Gone on in a next message: what either asks.
            on("search how long tomato seeds take", "add that to my garden plan") to IN_A_NOTE,
            on("busca en internet qué es el compost", "guárdalo como nota") to NEW_NOTE,
            on("cherche le prix du train pour Lyon", "ajoute-le à ma note de voyage") to IN_A_NOTE,
            on("such nach einem Brotrezept im Internet", "speicher das als Notiz") to NEW_NOTE,
            on("research pomodoro and make me a note", "in spanish please") to NEW_NOTE,
            on("cuál es la mejor época para visitar sintra?", "sí búscalo") to NOTHING,
            on("search online for good laptops", "only the cheap ones") to NOTHING,
            on("pesquisa o horário do museu", "e ao domingo?") to NOTHING
        )
    }
}
