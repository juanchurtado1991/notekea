package app.notekea.cards.presentation

import app.notekea.cards.data.GhostCardsReader
import app.notekea.cards.data.GhostChoicesReader
import app.notekea.cards.domain.AnswerCardUseCase
import app.notekea.cards.domain.CardAnswer
import app.notekea.cards.domain.MakeChoicesUseCase
import app.notekea.cards.domain.ReadDeckUseCase
import app.notekea.cards.domain.ReplaceCardUseCase
import app.notekea.cards.domain.RewriteCardUseCase
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

/** The Study tab: the cards due, one at a time, each answer written in its note, as multiple choice. */
@OptIn(ExperimentalCoroutinesApi::class)
class StudyViewModelTest : ViewModelTestBase() {
    private val store = FakeNoteContentStore()
    private val note = RelativePath("Capitals.md")
    private val engine = FakeLlmEngine()

    // Code review of 2026-11-11: two answers in a row each rewrote the note's old text, and the first was lost.
    @Test
    fun `two answers in a row are both scheduled, with no model`() = runTest(testDispatcher) {
        engine.readiness = Outcome.Failure(LlmError.NoModel)
        val viewModel = started()

        repeat(2) {
            viewModel.onIntent(StudyIntent.OnReveal)
            viewModel.onIntent(StudyIntent.OnAnswer(CardAnswer.GOOD))
        }

        advanceUntilIdle()

        assertEquals(
            2,
            store
                .texts
                .getValue(note)
                .split("<!--SR:")
                .size - 1
        )
    }

    // The deck read before the second answer was written brought its card back, to be scheduled twice.
    @Test
    fun `a card answered while the deck is read again does not come back`() = runTest(testDispatcher) {
        engine.readiness = Outcome.Failure(LlmError.NoModel)
        val viewModel = started()

        viewModel.onIntent(StudyIntent.OnReveal)
        viewModel.onIntent(StudyIntent.OnAnswer(CardAnswer.GOOD))
        advanceUntilIdle()

        // The text is read, and the answer comes before the reading ends.
        var isAnswered = false

        store.onRead = {
            if (!isAnswered) {
                isAnswered = true
                viewModel.onIntent(StudyIntent.OnReveal)
                viewModel.onIntent(StudyIntent.OnAnswer(CardAnswer.GOOD))
            }
        }

        viewModel.onIntent(StudyIntent.OnShownChange(true))
        advanceUntilIdle()

        assertEquals(
            null to 2,
            viewModel.state.value.current to viewModel.state.value.reviewed
        )
    }

    // The card left the sitting as reviewed though its note was never written, and nothing said so.
    @Test
    fun `an answer the note refuses brings its card back, not reviewed, and is said until the next`() =
        runTest(testDispatcher) {
            engine.readiness = Outcome.Failure(LlmError.NoModel)
            val viewModel = started()

            fun answered(): List<Any?> {
                viewModel.onIntent(StudyIntent.OnReveal)
                viewModel.onIntent(StudyIntent.OnAnswer(CardAnswer.GOOD))
                advanceUntilIdle()
                val state = viewModel.state.value
                return listOf(state.current?.answer, state.reviewed, state.hasFailed)
            }

            store.refused += note
            val refused = answered()
            store.refused -= note

            assertEquals(
                listOf(listOf<Any?>("Lima", 0, true), listOf<Any?>("Santiago", 1, false)),
                listOf(refused, answered())
            )
        }

    // "Use the new one" did nothing at all when the note could not be written.
    @Test
    fun `a new wording the note refuses is said, and stays to be tried again`() = runTest(testDispatcher) {
        engine.reply = { messages ->
            if ("rewrite" in messages.first().text) REWRITE else WRONG_PERU
        }

        val viewModel = started(HARD_DECK)
        viewModel.onIntent(StudyIntent.OnRewrite)
        advanceUntilIdle()

        store.refused += note
        viewModel.onIntent(StudyIntent.OnUseRewrite)
        advanceUntilIdle()
        val state = viewModel.state.value

        assertEquals(
            listOf<Any?>(true, "Which city is Peru's capital?"),
            listOf(state.hasFailed, state.shown.rewrite?.question)
        )
    }

    @Test
    fun `an answer tells the editors its note was rewritten, to carry their unsaved edits over`() =
        runTest(testDispatcher) {
            engine.readiness = Outcome.Failure(LlmError.NoModel)
            val viewModel = started()
            val effects = mutableListOf<StudyEffect>()

            val collector = launch {
                viewModel.effects.collect { effects += it }
            }

            viewModel.onIntent(StudyIntent.OnReveal)
            viewModel.onIntent(StudyIntent.OnAnswer(CardAnswer.GOOD))
            advanceUntilIdle()
            collector.cancel()

            assertEquals(
                listOf<StudyEffect>(
                    StudyEffect.NoteRewritten(note)
                ),
                effects
            )
        }

    @Test
    fun `a card is multiple choice, a right choice is Good, a wrong one Hard, and the next card is made ahead`() =
        runTest(testDispatcher) {
            engine.reply = { messages ->
                if ("Lima" in messages.last().text) WRONG_PERU else WRONG_CHILE
            }

            val viewModel = started()
            val peru = viewModel.state.value
            val peruChoices = peru.shown.choices!!

            viewModel.onIntent(StudyIntent.OnChoose(peruChoices.correct))
            val chosen = viewModel.state.value
            viewModel.onIntent(StudyIntent.OnNext)
            advanceUntilIdle()

            val chile = viewModel.state.value
            val chileChoices = chile.shown.choices!!

            val wrong = chileChoices.options.indices.first { it != chileChoices.correct }

            viewModel.onIntent(StudyIntent.OnChoose(wrong))
            viewModel.onIntent(StudyIntent.OnNext)
            advanceUntilIdle()

            assertEquals(
                listOf<Any?>(
                    listOf("Bogotá", "Lima", "Quito", "Santiago"),
                    true,
                    2,
                    listOf("250", "230")
                ),
                listOf(
                    peruChoices.options.sorted(),
                    chosen.shown.isAnswerShown && chosen.shown.chosen == peruChoices.correct,
                    engine.generated.size,
                    Regex(pattern = ",(\\d+)-->")
                        .findAll(input = store.texts.getValue(note))
                        .map {
                            it.groupValues[1]
                        }.toList()
                )
            )
        }

    @Test
    fun `a card answered while its choices are being made leaves the next card's own being made`() =
        runTest(testDispatcher) {
            val peruMade = CompletableDeferred<Unit>()
            val chileMade = CompletableDeferred<Unit>()

            val slow = object : LlmEngine by engine {
                override fun generate(messages: List<ChatMessage>, options: GenerationOptions) = flow {
                    val isPeru = "Lima" in messages.last().text
                    if (isPeru) peruMade.await() else chileMade.await()
                    emit(if (isPeru) WRONG_PERU else WRONG_CHILE)
                }
            }

            val viewModel = started(choicesEngine = slow)
            viewModel.onIntent(StudyIntent.OnReveal)
            viewModel.onIntent(StudyIntent.OnAnswer(CardAnswer.GOOD))
            advanceUntilIdle()

            peruMade.complete(Unit)
            advanceUntilIdle()
            val meanwhile = viewModel.state.value

            chileMade.complete(Unit)
            advanceUntilIdle()
            val after = viewModel.state.value.shown

            assertEquals(
                listOf<Any?>("Santiago", true, null, false, true),
                listOf(
                    meanwhile.current?.answer,
                    meanwhile.shown.isMakingChoices,
                    meanwhile.shown.choices,
                    after.isMakingChoices,
                    after.choices?.options?.contains("Santiago")
                )
            )
        }

    // Plan step 4, 2026-11-26: a hard card's new wording is proposed, and written only when the user chooses it.
    @Test
    fun `a hard card written anew is replaced in its note only when its new wording is chosen`() =
        runTest(testDispatcher) {
            engine.reply = { messages ->
                if ("rewrite" in messages.first().text) REWRITE else WRONG_PERU
            }

            val viewModel = started(HARD_DECK)

            viewModel.onIntent(StudyIntent.OnRewrite)
            advanceUntilIdle()
            val proposed = viewModel.state.value.shown.rewrite
                ?.question
            viewModel.onIntent(StudyIntent.OnKeepCard)
            val kept = store.texts.getValue(note)

            viewModel.onIntent(StudyIntent.OnRewrite)
            advanceUntilIdle()
            viewModel.onIntent(StudyIntent.OnUseRewrite)
            advanceUntilIdle()
            val shown = viewModel.state.value.current

            assertEquals(
                listOf<Any?>(
                    "Which city is Peru's capital?",
                    HARD_DECK,
                    "$SENTENCE\n\n#flashcards\nWhich city is Peru's capital?::Lima <!--source: $SENTENCE-->",
                    "Which city is Peru's capital?",
                    true
                ),
                listOf(proposed, kept, store.texts[note], shown?.question, shown?.isNew)
            )
        }

    // The developer's request of 2026-12-14: the cards of the folder asked for, not the whole vault's mixed.
    @Test
    fun `a deck chosen studies only its folder's cards, and All every one of them`() = runTest(testDispatcher) {
        engine.readiness = Outcome.Failure(LlmError.NoModel)
        val kmp = RelativePath("kmp/sdk/Kotlin.md")
        val viewModel = started(others = mapOf(kmp to KMP_DECK))
        val all = viewModel.state.value

        viewModel.onIntent(StudyIntent.OnDeckChoose(RelativePath("kmp")))
        advanceUntilIdle()
        val chosen = viewModel.state.value

        viewModel.onIntent(StudyIntent.OnDeckChoose(null))
        advanceUntilIdle()

        assertEquals(
            listOf<Any?>(
                listOf("kmp" to 1, "" to 2),
                3,
                listOf(kmp),
                3
            ),
            listOf(
                all.decks.map {
                    it.folder.value to it.due
                },
                all.allDue,
                chosen.due.map { it.note },
                viewModel.state.value.due.size
            )
        )
    }

    private fun TestScope.started(
        deck: String = DECK,
        others: Map<RelativePath, String> = emptyMap(),
        choicesEngine: LlmEngine = engine
    ): StudyViewModel {
        store.texts[note] = deck
        store.texts.putAll(others)
        store.suspendsLikeDisk = true

        val viewModel = StudyViewModel(
            VAULT,
            ReadDeckUseCase(store),
            AnswerCardUseCase(store),
            MakeChoicesUseCase(choicesEngine, GhostChoicesReader()),
            RewriteCardUseCase(engine, GhostCardsReader()),
            ReplaceCardUseCase(store),
            FakeLocalCalendar(),
            Clock.System
        )

        val tagged = (listOf(note) + others.keys).map { path ->
            entry(path = path.value).let {
                it.copy(metadata = it.metadata.copy(textTags = listOf("flashcards")))
            }
        }

        viewModel.onIntent(StudyIntent.OnNotesChange(tagged))
        viewModel.onIntent(StudyIntent.OnShownChange(true))
        advanceUntilIdle()

        return viewModel
    }

    private companion object {
        const val DECK = "#flashcards\nCapital of Peru::Lima\nCapital of Chile::Santiago"
        const val WRONG_PERU = "{\"wrong\":[\"Quito\",\"Bogotá\",\"lima \",\"Santiago\"]}"
        const val WRONG_CHILE = "{\"wrong\":[\"Buenos Aires\",\"Montevideo\",\"Asunción\"]}"
        const val SENTENCE = "The capital of Peru is Lima."
        const val KMP_DECK = "#flashcards\nWhat does KMP share?::Code"
        const val HARD_DECK =
            "$SENTENCE\n\n#flashcards\nCapital of Peru::Lima <!--source: $SENTENCE--> <!--SR:!2026-11-01,1,170-->"
        const val REWRITE = "{\"cards\":[{\"question\":\"Which city is Peru's capital?\",\"answer\":\"Lima\"}]}"
    }
}
