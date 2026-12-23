package app.notekea.chat.eval

import app.notekea.ai.data.LlamaLlmEngine
import app.notekea.ai.domain.ModelSetup
import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.frame.FrameInputs
import app.notekea.chat.domain.frame.TaskFramer
import app.notekea.chat.domain.frame.TurnFrames
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.turn.TurnSetup
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.TurnRouter
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.eval.blind.BlindExams
import app.notekea.chat.eval.blind.BlindPool
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.data.LlamaTextEmbedder
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.search.eval.EvalVault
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
 * Records the frame's decisions on the development exams and the unsealed blind pool, never the sealed exams, for
 * [FrameSnapshotTest] to replay without a model. Run it after a meant change to the frame: `./gradlew
 * :app:chatModelTest --tests '*FrameSnapshot*'`.
 */
class FrameSnapshotChatModelTest {
    private val folder = Path.of(System.getProperty("notekea.chat.models").orEmpty())
    private val size = ModelSize.fromId(System.getProperty("notekea.chat.size")) ?: ModelSize.LARGE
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

    private val engine = ReplyCache.around(llama, setup.modelPath)

    @AfterTest
    fun tearDown() {
        (engine as? ReplyCache)?.note()
        llama.close()
        embedder.close()
    }

    @Test
    fun `the frame's decisions on the exams are recorded`() = runBlocking {
        assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)))

        val exams = (BlindExams.all + BlindPool.unsealed).groupBy { it.vault }

        exams.forEach { (vault, list) ->
            FrameSnapshots.write(
                recorded(
                    vault,
                    list.flatMap { it.cases }
                )
            )
        }
    }

    // Each task's frame on [vault], built as a turn builds it, with its inputs and the model's replies.
    private suspend fun recorded(vault: String, cases: List<AgentWideCase>): FrameSnapshots.Vault {
        val indexed = EvalVault.of(vault, embedder, dispatchers)
        val notes = AgentEvalSetup.withMetadata(indexed, dispatchers)
        val cache = NoteTextCache(indexed.store)
        val vaultGuide = VaultGuide(cache)
        val router = TurnRouter(engine, GhostModelJson())
        val search = PassageSearch(embedder, indexed.index, cache, engine)
        val today = AgentEvalSetup.contextOf(notes).today
        val slots = Semaphore(SLOTS)

        val records = coroutineScope {
            cases
                .distinctBy { it.task }
                .map { case ->
                    async {
                        slots.withPermit {
                            val route = router.route(
                                TurnTask(case.task),
                                vaultGuide.skillsOf(indexed.path, notes)
                            )

                            if (route.kind.isReply) return@withPermit null

                            val replies = RecordedReplies(engine)

                            val framer = TaskFramer(
                                replies,
                                GhostModelJson()
                            )

                            val frames = TurnFrames(
                                framer,
                                search,
                                vaultGuide
                            )

                            val remembered = vaultGuide.memoryOf(indexed.path, notes)

                            val isChange = route.kind == WorkKind.ORGANIZE || route.kind == WorkKind.WRITE

                            val inputs = frames.inputsOf(
                                case.task,
                                indexed.path,
                                notes,
                                TurnSetup.relevantOf(case.task, remembered, route.isWeb),
                                isChange,
                                emptyList(),
                                today,
                                false,
                                route.asked?.days.orEmpty(),
                                route.asked?.timed.orEmpty()
                            )

                            val frame = FrameInputs.frameOf(framer, inputs, notes) { shown ->
                                vaultGuide.textsOf(indexed.path, shown)
                            }

                            FrameSnapshots.Record(
                                inputs,
                                replies.replies.toMap(),
                                FrameSnapshots.decisionOf(frame)
                            )
                        }
                    }
                }.awaitAll()
                .filterNotNull()
        }

        return FrameSnapshots.Vault(
            vault,
            notes.map { it.file.path },
            records
        )
    }

    private companion object {
        const val SLOTS = 4
    }
}
