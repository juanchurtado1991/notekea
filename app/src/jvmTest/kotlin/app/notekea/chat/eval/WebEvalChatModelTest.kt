package app.notekea.chat.eval

import app.notekea.ai.data.LlamaLlmEngine
import app.notekea.ai.domain.ModelSetup
import app.notekea.ai.domain.ModelSize
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.data.LlamaTextEmbedder
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.search.eval.EvalVault
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.toList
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
 * The web's evaluation (`docs/agent-web.md`, "How it is measured"): the 50 tasks of [WebEvalCases] worked by the one
 * loop on the real web, searched with DuckDuckGo and kept in `-PwebPages` so every model reads the same pages. The
 * person is played by the run: the sources it would tick are read. Graded by a person, from the report.
 */
class WebEvalChatModelTest {
    private val folder = Path.of(System.getProperty("notekea.chat.models").orEmpty())
    private val size =
        ModelSize.fromId(id = System.getProperty("notekea.chat.size")) ?: ModelSize.STANDARD
    private val dispatchers = JvmAppDispatchers()
    private val natives = Files.createTempDirectory("notekea-natives").toString()

    private val embedder = LlamaTextEmbedder(
        modelPath = System.getProperty("notekea.embedding.model").orEmpty(),
        nativeFolder = natives
    )

    private val setup = ModelSetup(
        size = size,
        modelPath = folder.resolve(EvalModels.FILES.getValue(size)).toString(),
        rerankerPath = folder.resolve("bge-reranker-v2-m3-Q4_K_M.gguf").toString(),
        slots = SLOTS,
        contextTokens = ModelSetup.CONTEXT_TOKENS,
        onGpu = true
    )

    private val engine = LlamaLlmEngine(
        setupSource = { Outcome.Success(value = setup) },
        nativeFolder = natives,
        dispatchers = dispatchers
    )

    private val trace = EvalTrace(engine = engine)

    private val web = WebEvalTools(engine = engine, embedder = embedder, dispatchers = dispatchers)

    @AfterTest
    fun tearDown() {
        engine.close()
        embedder.close()
    }

    @Test
    fun `the one loop is measured on the web's tasks`() = runBlocking {
        assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)))

        val picked = System
            .getProperty("notekea.chat.tasks")
            .orEmpty()
            .split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }

        val cases = WebEvalCases.all.filter { case ->
            picked.isEmpty() || picked.any { it in case.task.lowercase() }
        }

        val slots = Semaphore(permits = SLOTS)

        val results = coroutineScope {
            cases
                .map { case ->
                    async {
                        slots.withPermit { worked(case = case) }
                    }
                }
                .awaitAll()
        }

        File("build/reports/web-eval-${size.id}.md").run {
            parentFile.mkdirs()

            writeText(
                text = WebEvalReport.of(size = size.id, results = results, trace = trace)
            )
        }

        Unit
    }

    // The task worked as the person would go on with it, a turn at a time.
    private suspend fun worked(case: WebEvalCase): WebEvalResult {
        val start = System.nanoTime()

        val indexed = EvalVault.of(
            vault = AgentWideCases.VAULT,
            embedder = embedder,
            dispatchers = dispatchers
        )

        val notes = AgentEvalSetup.withWritten(
            indexed = indexed,
            notes = AgentEvalSetup.withMetadata(indexed, dispatchers),
            written = case.memory?.let { mapOf(VaultGuide.MEMORY.value to it) }.orEmpty()
        )

        val cache = NoteTextCache(contentStore = indexed.store)
        val runner = AgentEvalSetup.runnerOf(indexed, cache, engine)

        val loop = LoopEval.loopOf(
            engine = trace.recorded,
            embedder = embedder,
            indexed = indexed,
            runner = runner,
            pageReader = web.clips,
            webSearch = web.search,
            clipper = web.clips
        )

        val context = AgentEvalSetup.contextOf(notes = notes)

        val turns = WebPerson.turnsOf(task = case.task) { asked ->
            loop(asked, indexed.path, notes, context, null).toList()
        }

        return WebEvalResult(
            case = case,
            turns = turns,
            seconds = (System.nanoTime() - start) / NANOS_PER_SECOND
        )
    }

    private companion object {
        // Two tasks at a time: the searches wait for each other anyway, and the sites are asked politely.
        const val SLOTS = 2
        const val NANOS_PER_SECOND = 1_000_000_000L
    }
}
