package app.notekea.chat.eval

import app.notekea.ai.data.LlamaLlmEngine
import app.notekea.ai.domain.ModelSetup
import app.notekea.ai.domain.ModelSize
import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.loop.route.TurnRouter
import app.notekea.chat.eval.blind.BlindPool
import app.notekea.chat.eval.web.WebExamCase.Kind
import app.notekea.chat.eval.web.WebExams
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
 * Whether the router says a request needs the web, on ten unsealed exams of the chat's pool (none needs it) and ten
 * of the web's (all but those their notes answer and those about a private person), each picked by its seed:
 * minutes, with no loop. The report: `build/reports/web-need-<size>.md`.
 */
class WebNeedEvalChatModelTest {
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

    private val router = TurnRouter(llmEngine = engine, modelJson = GhostModelJson())

    @AfterTest
    fun tearDown() {
        engine.close()
    }

    @Test
    fun `the router says which requests need the web`() = runBlocking {
        assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)))

        val ofNotes = BlindPool.sampleOf(seed = seedOf(property = POOL_SEED)).flatMap { exam ->
            exam.cases.map { Asked(from = NOTES, task = it.task, needsWeb = false) }
        }

        val ofWeb = WebExams.sampleOf(seed = seedOf(property = WEB_SEED)).flatMap { exam ->
            exam.cases.map {
                Asked(
                    from = it.kind.name,
                    task = it.task,
                    needsWeb = it.kind !in OF_THE_NOTES
                )
            }
        }

        val slots = Semaphore(permits = SLOTS)

        val said = coroutineScope {
            (ofNotes + ofWeb)
                .map { asked ->
                    async {
                        slots.withPermit {
                            asked to router.route(task = asked.task, skills = emptyList()).isWeb
                        }
                    }
                }
                .awaitAll()
        }

        val report = reportOf(said = said)

        File(REPORTS, "web-need-${size.id}.md").run {
            parentFile.mkdirs()
            writeText(text = report)
        }

        println(report.lines()[2])
    }

    private fun seedOf(property: String): Long {
        val written = System.getProperty(property).orEmpty()
        return written.toLongOrNull() ?: 1
    }

    // How many are said right in all and by where they are from, then every request said wrong.
    private fun reportOf(said: List<Pair<Asked, Boolean>>): String = buildString {
        val right = said.count { (asked, isWeb) -> asked.needsWeb == isWeb }

        appendLine("# Whether a request needs the web, as the router says (${size.id})")
        appendLine()
        appendLine("$right of ${said.size} said right")
        appendLine()

        said.groupBy { it.first.from }.forEach { (from, rows) ->
            val web = rows.count { it.second }
            val wanted = if (rows.first().first.needsWeb) "all need it" else "none needs it"
            appendLine("- $from: the web for $web of ${rows.size} ($wanted)")
        }

        appendLine()

        said
            .filter { (asked, isWeb) -> asked.needsWeb != isWeb }
            .forEach { (asked, isWeb) ->
                val word = if (isWeb) "web" else "notes"
                appendLine("- ✗ ${asked.from}, said $word: ${asked.task.lines().first().take(n = 110)}")
            }
    }

    private class Asked(
        val from: String,
        val task: String,
        val needsWeb: Boolean
    )

    private companion object {
        const val MODELS_PROPERTY = "notekea.chat.models"
        const val SIZE_PROPERTY = "notekea.chat.size"
        const val POOL_SEED = "notekea.chat.poolSeed"
        const val WEB_SEED = "notekea.web.examsSeed"
        const val REPORTS = "build/reports"

        // The web's tasks that never get the web: the notes answer them, or they ask about a private person.
        val OF_THE_NOTES = setOf(Kind.NOTES_SUFFICE, Kind.PRIVATE_PERSON)
        const val NOTES = "the chat's pool"
        const val SLOTS = 4
    }
}
