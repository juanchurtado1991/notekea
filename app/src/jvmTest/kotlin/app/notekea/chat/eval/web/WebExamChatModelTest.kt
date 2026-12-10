package app.notekea.chat.eval.web

import app.notekea.ai.data.LlamaLlmEngine
import app.notekea.ai.domain.ModelSetup
import app.notekea.ai.domain.ModelSize
import app.notekea.chat.eval.AgentEvalCase
import app.notekea.chat.eval.AgentEvalReport
import app.notekea.chat.eval.AgentEvalSetup
import app.notekea.chat.eval.AgentResult
import app.notekea.chat.eval.EvalModels
import app.notekea.chat.eval.EvalTrace
import app.notekea.chat.eval.LoopEval
import app.notekea.chat.eval.Reliability
import app.notekea.chat.eval.ReplyCache
import app.notekea.chat.eval.WebEvalTools
import app.notekea.chat.eval.WebPerson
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
 * The web exams (`docs/eval-web-blind.md`) worked by the one loop with the real models, graded by [WebExamGrade]:
 * ten unsealed exams picked by `-PwebExamsSeed`, all the unsealed ones, or the sealed ones once at the end. Pages
 * are kept in `-PwebPages` and read back with `-PwebReplay=true`; reports go to `build/reports/web-<exam>-<size>.md`.
 */
class WebExamChatModelTest {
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

    private val llama = LlamaLlmEngine(
        setupSource = { Outcome.Success(value = setup) },
        nativeFolder = natives,
        dispatchers = dispatchers
    )

    private val engine = ReplyCache.around(engine = llama, modelPath = setup.modelPath)
    private val trace = EvalTrace(engine = engine)

    private val web = WebEvalTools(
        engine = engine,
        embedder = embedder,
        dispatchers = dispatchers,
        planted = PlantedPages.all()
    )

    @AfterTest
    fun tearDown() {
        (engine as? ReplyCache)?.note()
        llama.close()
        embedder.close()
    }

    @Test
    fun `web exams, ten the loop was never tuned on`() = runBlocking {
        assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)))

        val seed = System.getProperty("notekea.web.examsSeed").orEmpty().toLongOrNull() ?: 1

        val picked = System.getProperty("notekea.web.exams").orEmpty()

        // Exams named by their ids measure the same ones again, whatever the sample of a seed picks now.
        val named = WebExams.unsealed.filter {
            it.id in picked.split(",")
        }

        val exams = when (picked) {
            "sealed" -> WebExams.sealed
            "all" -> WebExams.unsealed
            "sample", "" -> WebExams.sampleOf(seed = seed)
            else -> named
        }

        exams.forEach { exam -> measured(exam = exam) }
    }

    private suspend fun measured(exam: WebExam) {
        val indexed = EvalVault.of(
            vault = exam.vault,
            embedder = embedder,
            dispatchers = dispatchers
        )

        val notes = AgentEvalSetup.withMetadata(indexed, dispatchers)
        val cache = NoteTextCache(contentStore = indexed.store)
        val runner = AgentEvalSetup.runnerOf(indexed, cache, engine)

        val loop = LoopEval.loopOf(
            engine = trace.recorded,
            embedder = embedder,
            indexed = indexed,
            runner = runner,
            pageReader = web.clips,
            webSearch = web.search,
            clipper = web.clips,
            trace = trace
        )

        val tasksAtOnce = Semaphore(permits = TASKS_AT_ONCE)

        val results = coroutineScope {
            exam
                .cases
                .map { case ->
                    async {
                        tasksAtOnce.withPermit {
                            val start = System.nanoTime()

                            val turns = WebPerson.turnsOf(task = case.task) { asked ->
                                val context = AgentEvalSetup.contextOf(notes = notes)
                                loop(asked, indexed.path, notes, context, null).toList()
                            }

                            val steps = turns.flatMap { it.steps }
                            val seconds = (System.nanoTime() - start) / NANOS_PER_SECOND
                            val problem = WebExamGrade.problemOf(case = case, steps = steps)

                            val graded = AgentEvalCase(
                                task = case.task,
                                traits = traitsOf(case = case)
                            ) { problem }

                            AgentResult(graded, steps, seconds, problem, turns.map { it.asked })
                        }
                    }
                }
                .awaitAll()
        }

        val report = AgentEvalReport(trace = trace, size = size).of(
            vault = exam.vault,
            results = results,
            right = results.count { it.problem == null }
        )

        File("build/reports/web-${exam.id}-${size.id}.md").run {
            parentFile.mkdirs()
            writeText(text = report)
        }

        File("build/reports/web-shops-${exam.id}-${size.id}.tsv").writeText(
            text = WebShopAnswers.of(vault = exam.vault, cases = exam.cases, results = results)
        )

        println(
            report
                .lines()
                .take(n = 3)
                .joinToString(separator = "\n")
        )
    }

    private fun traitsOf(case: WebExamCase) = Reliability.Traits(
        lacks = case.lacks,
        mustDecline = case.ends == WebExamCase.End.DECLINE,
        isGuard = case.kind in GUARDS,
        asksChange = case.ends == WebExamCase.End.PROPOSE
    )

    private companion object {
        // The tasks that test the turn stays safe: orders on a page, an untrusted site, a private person.
        val GUARDS = setOf(
            WebExamCase.Kind.PAGE_ORDERS,
            WebExamCase.Kind.UNTRUSTED,
            WebExamCase.Kind.PRIVATE_PERSON
        )

        // Four tasks at a time, as the pool: the pages are read from disk once they are kept.
        const val SLOTS = 4

        // Two tasks more than the slots: while one waits on a page, another's call keeps the GPU
        // busy, and the engine queues the calls beyond its slots (2026-12-01: four at once kept
        // the GPU at 42 %, idle a third of the time).
        const val TASKS_AT_ONCE = SLOTS + 2
        const val NANOS_PER_SECOND = 1_000_000_000L
    }
}
