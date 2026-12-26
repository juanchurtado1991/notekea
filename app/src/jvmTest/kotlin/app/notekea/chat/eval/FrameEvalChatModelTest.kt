package app.notekea.chat.eval

import app.notekea.ai.data.LlamaLlmEngine
import app.notekea.ai.domain.ModelSetup
import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.frame.TaskFramer
import app.notekea.chat.domain.frame.TurnFrames
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.turn.TurnSetup
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.TurnRouter
import app.notekea.chat.eval.blind.BlindExams
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.data.LlamaTextEmbedder
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.search.eval.EvalVault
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
 * The frame alone, without the loop: for each task that has an end, whether the frame is open when the task must be
 * asked back and settled when it must not. Never on the fresh vault or the pool, whose tasks are read by cause only.
 */
class FrameEvalChatModelTest {
    private val folder = Path.of(System.getProperty("notekea.chat.models").orEmpty())
    private val size = ModelSize.fromId(System.getProperty("notekea.chat.size")) ?: ModelSize.STANDARD
    private val dispatchers = JvmAppDispatchers()
    private val natives = Files.createTempDirectory("notekea-natives").toString()
    private val embedder = LlamaTextEmbedder(
        System.getProperty("notekea.embedding.model").orEmpty(),
        natives
    )

    private val setup = ModelSetup(
        size,
        folder.resolve(EvalModels.FILES.getValue(size)).toString(),
        folder.resolve("bge-reranker-v2-m3-Q4_K_M.gguf").toString(),
        SLOTS,
        ModelSetup.CONTEXT_TOKENS,
        true
    )

    private val llama = LlamaLlmEngine(
        { Outcome.Success(setup) },
        natives,
        dispatchers
    )

    // The model, its replies kept on disk when a round asks for it (`ReplyCache`).
    private val engine = ReplyCache.around(llama, setup.modelPath)

    @AfterTest
    fun tearDown() {
        (engine as? ReplyCache)?.note()
        llama.close()
        embedder.close()
    }

    @Test
    fun `the frame alone is measured on the tuned and development tasks`() = runBlocking {
        assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)))

        val wide = AgentWideCases.VAULT
        val memory = VaultGuide.MEMORY.value
        val settling = mapOf(memory to AgentMemoryCases.SETTLING)

        val clear = AgentUnseenCases.all.filter { it.ends != AgentWideCase.End.ASK }

        val tuned = listOf(
            framed(wide, AgentWideCases.all),
            framed(wide, AgentWideHeldOutCases.all),
            framed(wide, AgentUnseenCases.all),
            framed(wide, AgentMemoryCases.settled + clear + AgentMemoryCases.uses, settling),
            framed(wide, AgentMemoryCases.followed, mapOf(memory to AgentMemoryCases.WRONG))
        ).flatten()

        val development = BlindExams.all.flatMap { framed(it.vault, it.cases) }

        write("frame-tuned", tuned)

        write("frame-dev", development)
    }

    // Each task's frame on [vault], built as a turn builds it: routed, its memory, then the frame.
    private suspend fun framed(
        vault: String,
        cases: List<AgentWideCase>,
        written: Map<String, String> = emptyMap()
    ): List<FrameVerdict> {
        val indexed = EvalVault.of(vault, embedder, dispatchers)

        val notes = AgentEvalSetup.withWritten(
            indexed,
            AgentEvalSetup.withMetadata(indexed, dispatchers),
            written
        )

        val cache = NoteTextCache(indexed.store)

        // A trace of each set's own, as the memory's sets ask the unseen tasks again.
        val trace = EvalTrace(engine)
        val vaultGuide = VaultGuide(cache)

        val router = TurnRouter(trace.recorded, GhostModelJson())

        val frames = TurnFrames(
            TaskFramer(trace.recorded, GhostModelJson()),
            PassageSearch(embedder, indexed.index, cache, engine),
            vaultGuide
        )

        val slots = Semaphore(SLOTS)

        return coroutineScope {
            cases
                .map { case ->
                    async {
                        slots.withPermit {
                            val route = router.route(
                                TurnTask(case.task),
                                vaultGuide.skillsOf(indexed.path, notes)
                            )

                            val remembered = vaultGuide.memoryOf(indexed.path, notes)
                            val relevant = TurnSetup.relevantOf(case.task, remembered, route.isWeb)

                            val frame = if (route.kind.isReply) {
                                null
                            } else {
                                TurnSetup.frameOf(
                                    TurnTask(case.task),
                                    indexed.path,
                                    notes,
                                    relevant,
                                    route.kind,
                                    frames = frames,
                                    context = AgentEvalSetup.contextOf(notes),
                                    openNote = null,
                                    isScoped = false
                                )
                            }

                            FrameVerdict(
                                case.task,
                                case.ends == AgentWideCase.End.ASK,
                                frame = frame,
                                calls = trace.of(case.task)
                            )
                        }
                    }
                }.awaitAll()
        }
    }

    private fun write(name: String, verdicts: List<FrameVerdict>) {
        val report = FrameEvalReport.of(
            "The frame alone, $name (${size.id})",
            verdicts
        )

        File("build/reports/$name-${size.id}.md").run {
            parentFile.mkdirs()
            writeText(report)
        }

        println(
            report
                .lines()
                .take(n = 4)
                .joinToString("\n")
        )
    }

    private companion object {
        const val SLOTS = 4
    }
}
