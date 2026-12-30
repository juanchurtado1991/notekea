package app.notekea.cards.eval

import app.notekea.chat.eval.EvalModels
import app.notekea.chat.eval.ReplyCache
import app.notekea.chat.eval.blind.BlindExams
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.text.NoteSections
import app.notekea.core.notes.domain.text.OutlineFinder
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.feature.ai.data.LlamaLlmEngine
import app.notekea.feature.ai.domain.ModelSetup
import app.notekea.feature.cards.data.GhostCardsReader
import app.notekea.feature.cards.data.GhostChoicesReader
import app.notekea.feature.cards.domain.making.CardVerdict
import app.notekea.feature.cards.domain.making.MakeCardsUseCase
import app.notekea.feature.cards.domain.making.MakeChoicesUseCase
import app.notekea.feature.cards.domain.study.StudyCard
import app.notekea.search.eval.EvalVault
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.random.Random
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
 * Study cards made from every dev-vault note long enough to study and from the other vaults' long notes, read by counts
 * (`CardsEvalReport`). Run as `measure.sh <label> cards <size>`.
 */
class CardsEvalChatModelTest {
    private val folder = Path.of(System.getProperty("notekea.chat.models").orEmpty())
    private val size = ModelSize.fromId(System.getProperty("notekea.chat.size")) ?: ModelSize.STANDARD
    private val dispatchers = JvmAppDispatchers()
    private val natives = Files.createTempDirectory("notekea-natives").toString()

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
    }

    @Test
    fun `the cards are measured on the dev vaults and the long notes`() = runBlocking {
        assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)))

        val dev = BlindExams.all.flatMap { exam ->
            made(
                exam.vault,
                EvalVault
                    .committed(vault = exam.vault)
                    .filterValues { it.length >= MIN_CHARS }
            )
        }

        val long = LONG.flatMap { (vault, notes) ->
            made(
                vault,
                EvalVault
                    .committed(vault = vault)
                    .filterKeys {
                        it.value in notes
                    }
            )
        }

        write("cards-dev", dev)

        write("cards-long", long)
    }

    // The cards made from each of [texts], as the app makes them.
    private suspend fun made(vault: String, texts: Map<RelativePath, String>): List<NoteCards> {
        val store = FakeNoteContentStore()
        store.texts.putAll(texts)

        val cards = MakeCardsUseCase(
            engine,
            GhostCardsReader(),
            store,
            NoteSections(OutlineFinder())
        )

        val choices = MakeChoicesUseCase(
            engine,
            GhostChoicesReader(),
            Random(1)
        )

        val slots = Semaphore(SLOTS)

        return coroutineScope {
            texts
                .entries
                .sortedBy { it.key.value }
                .map { (path, text) ->
                    async {
                        slots.withPermit {
                            val judged = cards.judged(vault, path)

                            val made = (judged as? Outcome.Success)?.value.orEmpty()

                            // The first card kept asked as a multiple choice, as the Study tab asks it.
                            val first = made.firstOrNull { it.verdict == CardVerdict.KEPT }

                            val chosen = first?.let {
                                choices(
                                    card = StudyCard(
                                        path,
                                        0,
                                        it.card.question,
                                        it.card.answer
                                    )
                                ) != null
                            }

                            NoteCards(
                                vault,
                                path.bare(),
                                text,
                                made,
                                (judged as? Outcome.Failure)?.error?.name,
                                chosen
                            )
                        }
                    }
                }.awaitAll()
        }
    }

    private fun write(name: String, notes: List<NoteCards>) {
        val report = CardsEvalReport(
            notes = notes,
            cut = CUT
        ).of("The study cards, $name (${size.id})")

        File("build/reports/$name-${size.id}.md").run {
            parentFile.mkdirs()
            writeText(report)
        }

        // The cards kept, a line each, for the cards' judge (`CardsJudgeChatModelTest`).
        File("build/reports/$name-${size.id}.tsv").writeText(
            notes
                .flatMap { note ->
                    note.kept.map {
                        MadeCard(
                            note.vault,
                            note.note,
                            it.card.sentence,
                            it.card.question,
                            it.card.answer
                        ).line()
                    }
                }.joinToString("\n")
        )

        println(
            report
                .lines()
                .take(n = 3)
                .joinToString("\n")
        )
    }

    private companion object {
        const val SLOTS = 4

        // A note shorter than this is a list of links or a stub, with little to study.
        const val MIN_CHARS = 400

        // The part of a note the model is given (`CardsPrompt`).
        const val CUT = 8_000

        // The committed notes longer than the part the model is given, outside the blind vaults.
        val LONG = mapOf(
            "Agent Eval" to setOf(
                "Contracts/Service agreement.md",
                "Contracts/Contrato de arrendamiento.md",
                "Study/Sleep and memory, reading notes.md",
                "Documents/Volunteer handbook.md"
            ),
            "Ghost Serializer" to setOf(
                "ghost-serialization/ghost-serialization.md",
                "ghost-compiler/ghost-compiler.md"
            )
        )
    }
}
