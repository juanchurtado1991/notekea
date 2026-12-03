package app.notekea.cards.eval

import app.notekea.ai.data.LlamaLlmEngine
import app.notekea.ai.domain.ModelSetup
import app.notekea.ai.domain.ModelSize
import app.notekea.cards.data.GhostCardsReader
import app.notekea.cards.domain.CardKind
import app.notekea.cards.domain.CardKinds
import app.notekea.cards.domain.ProposedCard
import app.notekea.chat.eval.EvalModels
import app.notekea.chat.eval.ReplyCache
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
 * The maker's word on what a card asks ([CardKinds]) against the developer's reviews of 40 cards each
 * (`resources/cards`): how many it leaves out of those he found not worth studying, and keeps of those he did. Minutes
 * with any size's model, before the hours a cards run and its judge take.
 */
class CardKindsChatModelTest {
    private val folder = Path.of(System.getProperty("notekea.chat.models").orEmpty())
    private val size =
        ModelSize.fromId(id = System.getProperty("notekea.chat.size")) ?: ModelSize.LARGE
    private val dispatchers = JvmAppDispatchers()
    private val natives = Files.createTempDirectory("notekea-natives").toString()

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
    private val kinds = CardKinds(llmEngine = engine, reader = GhostCardsReader())
    private val slots = Semaphore(permits = SLOTS)

    @AfterTest
    fun tearDown() {
        (engine as? ReplyCache)?.note()
        llama.close()
    }

    @Test
    fun `the kinds given to the reviewed cards are measured against the developer's word on each`() =
        runBlocking {
            assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)))

            val cards = reviewed()

            val given = coroutineScope {
                cards
                    .map { card ->
                        async {
                            slots.withPermit { kinds.of(title = card.note, card = card.card) }
                        }
                    }
                    .awaitAll()
            }

            val report = reportOf(sorted = cards.zip(other = given))

            File("build/reports/cards-kinds-${size.id}.md").run {
                parentFile.mkdirs()
                writeText(text = report)
            }

            println(
                report
                    .lines()
                    .take(n = SUMMARY_LINES)
                    .joinToString(separator = "\n")
            )
        }

    // Every card of the reviews that say whether it is worth studying, with the developer's word on it.
    private fun reviewed(): List<ReviewedCard> = File(REVIEWS)
        .listFiles()
        .orEmpty()
        .filter { it.name.startsWith(prefix = "review-") }
        .sortedBy { it.name }
        .flatMap { review ->
            val lines = review.readLines()
            val header = lines.first().split('\t')

            lines
                .drop(n = 1)
                .map { header.zip(other = it.split('\t')).toMap() }
                .filter { it.containsKey(key = WORTH) }
                .map { ReviewedCard.of(review = review.name, row = it) }
        }

    // How the kinds given agree with the developer: the counts, each kind's cards by his word, and where they differ.
    private fun reportOf(sorted: List<Pair<ReviewedCard, CardKind?>>): String {
        val kept = sorted.filter { isKept(kind = it.second) }
        val worth = sorted.count { it.first.isWorth }
        val keptWorth = kept.count { it.first.isWorth }
        val left = sorted.size - kept.size
        val leftRightly = left - (worth - keptWorth)
        val agreed = keptWorth + leftRightly

        val byKind = CardKind.entries.map { kind ->
            val its = sorted.filter { it.second == kind }
            "| ${kind.id} | ${its.count { it.first.isWorth }} | ${its.count { !it.first.isWorth }} |"
        }

        val missed = sorted
            .filter { (card, kind) ->
                card.isWorth != isKept(kind = kind)
            }
            .map { (card, kind) ->
                "- ${card.review} ${card.number}, he ${if (card.isWorth) "yes" else "no"}, " +
                    "${kind?.id ?: "unread"}: ${card.card.question} → ${card.card.answer}"
            }

        return buildString {
            appendLine("# The maker's kinds against the developer's reviews (${size.id})")
            appendLine()

            appendLine(
                "Agree $agreed of ${sorted.size}: of the $worth cards he finds worth studying $keptWorth are " +
                    "kept, of the ${sorted.size - worth} he does not $leftRightly are left out; " +
                    "${sorted.count { it.second == null }} unread. Of the ${kept.size} kept he finds " +
                    "$keptWorth worth it (${percent(part = keptWorth, whole = kept.size)} %)."
            )

            appendLine()
            appendLine("| Kind | He: worth it | He: not |")
            appendLine("|---|---|---|")
            byKind.forEach { appendLine(it) }
            appendLine()
            appendLine("## Not agreed")
            appendLine()
            missed.forEach { appendLine(it) }
        }
    }

    // A card the model could not sort stays, as the cards' maker keeps it.
    private fun isKept(kind: CardKind?): Boolean = kind?.isStudied != false

    private fun percent(part: Int, whole: Int): Int = if (whole == 0) 0 else part * PERCENT / whole

    // A card of a review, and whether the developer found it worth studying.
    private data class ReviewedCard(
        val review: String,
        val number: String,
        val note: String,
        val card: ProposedCard,
        val isWorth: Boolean
    ) {
        companion object {
            fun of(review: String, row: Map<String, String>): ReviewedCard = ReviewedCard(
                review = review,
                number = row["number"].orEmpty(),
                note = row["note"].orEmpty(),
                card = ProposedCard(
                    question = row["question"].orEmpty(),
                    answer = row["answer"].orEmpty(),
                    sentence = row["sentence"].orEmpty()
                ),
                isWorth = row[WORTH] == "yes"
            )
        }
    }

    private companion object {
        const val SLOTS = 4
        const val PERCENT = 100
        const val SUMMARY_LINES = 3
        const val REVIEWS = "src/jvmTest/resources/cards"

        // The reviews' column of whether a card is worth studying.
        const val WORTH = "memorable"
    }
}
