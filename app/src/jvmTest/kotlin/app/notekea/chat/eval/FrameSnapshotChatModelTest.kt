package app.notekea.chat.eval

import app.notekea.ai.data.LlamaLlmEngine
import app.notekea.ai.domain.ModelSetup
import app.notekea.ai.domain.ModelSize
import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.loop.FrameInputs
import app.notekea.chat.domain.loop.TaskFramer
import app.notekea.chat.domain.loop.TurnFrames
import app.notekea.chat.domain.loop.TurnRouter
import app.notekea.chat.domain.loop.TurnSetup
import app.notekea.chat.domain.loop.WorkKind
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.eval.blind.BlindExams
import app.notekea.chat.eval.blind.BlindPool
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.data.LlamaTextEmbedder
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.search.eval.EvalVault
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.junit.Assume.assumeTrue
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * Records the frame's decisions on the development exams and the unsealed blind pool, never the sealed exams, for
 * [FrameSnapshotTest] to replay without a model (`docs/loop-frame-plan.md`, step 1). Run it with the 12B and its
 * reply cache after a change to the frame that is meant: `./gradlew :app:chatModelTest --tests '*FrameSnapshot*'`.
 */
class FrameSnapshotChatModelTest {
    private val folder = Path.of(System.getProperty("notekea.chat.models").orEmpty())
    private val size =
        ModelSize.fromId(id = System.getProperty("notekea.chat.size")) ?: ModelSize.LARGE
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
                vault = recorded(
                    vault = vault,
                    cases = list.flatMap { it.cases }
                )
            )
        }
    }

    // Each task's frame on [vault], built as a turn builds it, with its inputs and the model's replies.
    private suspend fun recorded(vault: String, cases: List<AgentWideCase>): FrameSnapshots.Vault {
        val indexed = EvalVault.of(vault = vault, embedder = embedder, dispatchers = dispatchers)
        val notes = AgentEvalSetup.withMetadata(indexed, dispatchers)
        val cache = NoteTextCache(contentStore = indexed.store)
        val vaultGuide = VaultGuide(noteTextCache = cache)
        val router = TurnRouter(llmEngine = engine, modelJson = GhostModelJson())
        val search = PassageSearch(embedder, indexed.index, cache, engine)
        val today = AgentEvalSetup.contextOf(notes = notes).today
        val slots = Semaphore(permits = SLOTS)

        val records = coroutineScope {
            cases
                .distinctBy { it.task }
                .map { case ->
                    async {
                        slots.withPermit {
                            val route = router.route(
                                task = case.task,
                                skills = vaultGuide.skillsOf(indexed.path, notes)
                            )

                            if (route.kind.isReply) return@withPermit null

                            val replies = RecordedReplies(engine = engine)

                            val framer = TaskFramer(
                                llmEngine = replies,
                                modelJson = GhostModelJson()
                            )

                            val frames = TurnFrames(
                                framer = framer,
                                passageSearch = search,
                                vaultGuide = vaultGuide
                            )

                            val remembered = vaultGuide.memoryOf(indexed.path, notes)

                            val isChange =
                                route.kind == WorkKind.ORGANIZE || route.kind == WorkKind.WRITE

                            val inputs = frames.inputsOf(
                                task = case.task,
                                vaultPath = indexed.path,
                                notes = notes,
                                memory = TurnSetup.relevantOf(case.task, remembered, route.kind),
                                isChange = isChange,
                                openNote = null,
                                today = today
                            )

                            val byPath = notes.associateBy { it.file.path }

                            val shown = FrameInputs.pathsOf(
                                inputs = inputs,
                                notes = notes
                            ).mapNotNull {
                                byPath[it]
                            }

                            val texts = vaultGuide.textsOf(indexed.path, shown)
                            val frame = FrameInputs.frameOf(framer, inputs, notes, texts)

                            FrameSnapshots.Record(
                                inputs = inputs,
                                replies = replies.replies.toMap(),
                                decision = FrameSnapshots.decisionOf(frame = frame)
                            )
                        }
                    }
                }
                .awaitAll()
                .filterNotNull()
        }

        return FrameSnapshots.Vault(
            name = vault,
            notes = notes.map { it.file.path },
            records = records
        )
    }

    private companion object {
        const val SLOTS = 4
    }
}
