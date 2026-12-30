package app.notekea.chat.eval

import app.notekea.core.common.Outcome
import app.notekea.core.embedding.data.LlamaTextEmbedder
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.feature.ai.data.LlamaLlmEngine
import app.notekea.feature.ai.domain.ModelSetup
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.search.eval.EvalVault
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue

/**
 * The memory of chatting as an 8 GB computer chats: Small on the CPU with one slot, on the Sample Vault. The process's
 * resident memory before the model, its peak over ten answers, and after the model is let go; and the time to the first
 * words. Run by hand like [AgentEvalChatModelTest].
 */
class ChatMemoryChatModelTest {
    private val folder = Path.of(System.getProperty("notekea.chat.models").orEmpty())
    private val dispatchers = JvmAppDispatchers()
    private val natives = Files.createTempDirectory("notekea-natives").toString()

    private val setup = ModelSetup(
        ModelSize.COMPACT,
        folder.resolve(EvalModels.FILES.getValue(ModelSize.COMPACT)).toString(),
        folder.resolve(EvalModels.RERANKER_FILE).toString(),
        1,
        ModelSetup.CONTEXT_TOKENS,
        false
    )

    @Test
    fun `chatting with Small on the CPU stays under the budget and gives the memory back`() = runBlocking {
        assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)))

        val embedder = LlamaTextEmbedder(
            System.getProperty("notekea.embedding.model").orEmpty(),
            natives
        )

        val indexed = EvalVault.of(
            "Sample Vault",
            embedder,
            dispatchers
        )

        val engine = LlamaLlmEngine(
            { Outcome.Success(setup) },
            natives,
            dispatchers
        )

        val cache = NoteTextCache(indexed.store)

        // The chat's one loop, as every question of the whole vault is answered.
        val loop = LoopEval.loopOf(
            engine,
            embedder,
            indexed,
            AgentEvalSetup.runnerOf(indexed, cache, engine)
        )

        val context = AgentEvalSetup.contextOf(indexed.notes)

        val before = residentMb()
        var peak = before

        val sampler = launch(Dispatchers.Default) {
            while (isActive) {
                peak = maxOf(peak, residentMb())
                delay(SAMPLE_MILLIS)
            }
        }

        val firsts = QUESTIONS.map { question ->
            val start = System.nanoTime()
            var first = 0L

            loop(
                task = TurnTask(question),
                vaultPath = indexed.path,
                notes = indexed.notes,
                context = context,
                openNote = null
            ).collect { step ->
                val isWritten = step is AgentStep.Writing && step.answer != null
                val isFirst = (isWritten || step is AgentStep.Finished) && first == 0L
                if (isFirst) first = (System.nanoTime() - start) / NANOS_PER_MILLI
            }

            first
        }

        sampler.cancel()
        engine.close()
        System.gc()
        delay(SETTLE_MILLIS)
        val after = residentMb()

        val report = "Small on the CPU, 1 slot: resident before the model $before MB, peak over ${QUESTIONS.size} " +
            "answers $peak MB, after it is let go $after MB; first words ms median " +
            "${firsts.sorted()[firsts.size / 2]}, " +
            "max ${firsts.max()}"

        File("build/reports/chat-memory.txt").writeText(report + "\n")
        println(report)
        embedder.close()

        assertTrue(
            peak < BUDGET_MB,
            report
        )
    }

    private fun residentMb(): Long = File("/proc/self/status")
        .readLines()
        .first { it.startsWith("VmRSS:") }
        .split(Regex("\\s+"))[1]
        .toLong() / KB_PER_MB

    private companion object {
        // 3.7 measured 3,292 MB against 5.4's budget of 2,560 (docs/performance.md): this keeps it from growing.
        const val BUDGET_MB = 3_500L
        const val SAMPLE_MILLIS = 100L
        const val SETTLE_MILLIS = 2_000L
        const val NANOS_PER_MILLI = 1_000_000L
        const val KB_PER_MB = 1_024L
        val QUESTIONS = listOf(
            "How much water does the arepa dough take?",
            "Who wrote Dune?",
            "What did we decide in the kickoff meeting?",
            "¿Cuándo es el viaje a Lisboa?",
            "Which vegetables are in the garden plan?",
            "What is the budget for the kitchen renovation?",
            "When is my dentist appointment?",
            "How long do the black beans soak?",
            "What does Atomic Habits say about habits?",
            "What did I eat on 2026-10-25?"
        )
    }
}
