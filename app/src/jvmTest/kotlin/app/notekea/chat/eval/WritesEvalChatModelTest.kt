package app.notekea.chat.eval

import app.notekea.core.common.Outcome
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.feature.ai.data.LlamaLlmEngine
import app.notekea.feature.ai.domain.ModelSetup
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.RequestReader
import app.notekea.feature.chat.domain.understand.Writes
import app.notekea.feature.chat.domain.understand.Writes.IN_A_NOTE
import app.notekea.feature.chat.domain.understand.Writes.NEW_NOTE
import app.notekea.feature.chat.domain.understand.Writes.NOTHING
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.junit.Assume.assumeTrue

/**
 * What the one reading of a request says it asks written, in six languages, with no loop. Report:
 * `build/reports/writes-<size>.md`.
 */
class WritesEvalChatModelTest {
    private val folder = Path.of(System.getProperty(MODELS_PROPERTY).orEmpty())
    private val size = ModelSize.fromId(System.getProperty(SIZE_PROPERTY)) ?: ModelSize.COMPACT

    private val setup = ModelSetup(
        size,
        folder.resolve(EvalModels.FILES.getValue(size)).toString(),
        folder.resolve(EvalModels.RERANKER_FILE).toString(),
        SLOTS,
        ModelSetup.CONTEXT_TOKENS,
        true
    )

    private val engine = LlamaLlmEngine(
        { Outcome.Success(setup) },
        Files.createTempDirectory("notekea-natives").toString(),
        JvmAppDispatchers()
    )

    private val reader = RequestReader(engine, GhostModelJson())

    @AfterTest
    fun tearDown() {
        engine.close()
    }

    @Test
    fun `a request is read for what it asks written`() = runBlocking {
        assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)))

        val slots = Semaphore(SLOTS)

        val said = coroutineScope {
            ASKED
                .map { (task, expected) ->
                    async {
                        slots.withPermit { Triple(task, expected, reader.of(task)?.writes) }
                    }
                }.awaitAll()
        }

        val right = said.count { (_, expected, writes) -> writes == expected }

        val lines = said.map { (task, expected, writes) ->
            "- ${if (writes == expected) "right" else "WRONG"}: $writes, expected $expected: $task"
        }

        val report = "$right of ${said.size} said right\n\n" + lines.joinToString("\n")

        File("build/reports/writes-${size.id}.md").run {
            parentFile.mkdirs()
            writeText(report)
        }

        println(report)
    }

    private companion object {
        const val MODELS_PROPERTY = "notekea.chat.models"
        const val SIZE_PROPERTY = "notekea.chat.size"
        const val SLOTS = 4

        private fun on(request: String, next: String): TurnTask = TurnTask(request).goingOn(next)

        const val PAGE = "https://en.wikipedia.org/wiki/Bushel"

        val ASKED = listOf(
            TurnTask("research basil pruning and draft a note about it") to NEW_NOTE,
            TurnTask("look up ramen online and create a page for it") to NEW_NOTE,
            TurnTask("make detailed notes of $PAGE") to NEW_NOTE,
            TurnTask("save $PAGE as a note") to NEW_NOTE,
            TurnTask("investiga cómo hacer compost en casa y hazme una nota con las fuentes") to NEW_NOTE,
            TurnTask("busca la mejor tierra para helechos y apúntamelo") to NEW_NOTE,
            TurnTask("cherche comment tailler le basilic et fais-moi une note") to NEW_NOTE,
            TurnTask("pesquisa receitas de pão e guarda numa nota nova") to NEW_NOTE,
            TurnTask("such im Internet nach Wanderwegen und schreib mir eine Notiz") to NEW_NOTE,
            TurnTask("look up what to see in Lisbon and add it to my Lisbon trip note") to IN_A_NOTE,
            TurnTask("find three good books on statistics and add them to my reading list") to IN_A_NOTE,
            TurnTask("averigua cuántas páginas tiene dune y ponlo en su nota") to IN_A_NOTE,
            TurnTask("add what $PAGE says to the garden plan") to IN_A_NOTE,
            TurnTask("cherche le prix du train et ajoute-le à ma note de voyage") to IN_A_NOTE,
            TurnTask("cerca gli orari del museo e aggiungili alla nota Viaggio a Roma") to IN_A_NOTE,
            TurnTask("such den Preis und trag ihn in meine Budget-Notiz ein") to IN_A_NOTE,
            TurnTask("search the web for how to keep basil from flowering") to NOTHING,
            TurnTask("how to add a column in excel, look it up online") to NOTHING,
            TurnTask("busca en internet lo que dice mi nota de sueño sobre el sueño REM") to NOTHING,
            TurnTask("check online whether the hotels in my Lisbon trip note have good reviews") to NOTHING,
            TurnTask("search for good laptops and put them in a table") to NOTHING,
            TurnTask("what does $PAGE say about its history?") to NOTHING,
            TurnTask("delete the note that links to $PAGE") to NOTHING,
            TurnTask("cherche sur internet comment faire du levain") to NOTHING,
            TurnTask("pesquisa na internet quanto custa um bilhete para Faro") to NOTHING,
            TurnTask("was kostet ein Flug nach Rom? schau im Internet nach") to NOTHING,
            // From the third web suite, its held-out twin and their reviews: the topic's own verbs ask nothing kept.
            TurnTask("look it up online: how do you clean quartz countertops") to NOTHING,
            TurnTask("search online the best way to write a cover letter") to NOTHING,
            TurnTask("busca en internet cómo guardar semillas") to NOTHING,
            TurnTask("busca en internet como podar tomates y escribeme un resumen corto") to NOTHING,
            TurnTask("look up tomato varieties and put them in a table") to NOTHING,
            TurnTask("garden plan in one line pls") to NOTHING,
            TurnTask("resúmeme todas las notas de reuniones") to NOTHING,
            TurnTask("research pomodoro online and make me a note") to NEW_NOTE,
            TurnTask("busca en internet cómo podar albahaca y guárdalo") to NEW_NOTE,
            TurnTask("resume las reuniones en una nota") to NEW_NOTE,
            TurnTask("make a summary note of my meetings") to NEW_NOTE,
            TurnTask("lee $PAGE y pásalo a una nota") to NEW_NOTE,
            TurnTask("look up things to do in Sintra and add them to my trip") to IN_A_NOTE,
            TurnTask("busca en internet cómo podar y actualiza mi plan de jardín") to IN_A_NOTE,
            TurnTask("rewrite the garden plan in one line") to IN_A_NOTE,
            TurnTask("incluye un resumen en dos frases al inicio del plan del jardín") to IN_A_NOTE,
            // A task's own words name another change.
            TurnTask("Add pay the property tax to Finances") to IN_A_NOTE,
            TurnTask("añade revisar las etiquetas del archivo a Finances") to IN_A_NOTE,
            TurnTask("add move the couch to my Home note") to IN_A_NOTE,
            TurnTask("add the tag couch to Home") to NOTHING,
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
