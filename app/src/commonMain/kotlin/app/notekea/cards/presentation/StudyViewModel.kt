package app.notekea.cards.presentation

import androidx.lifecycle.viewModelScope
import app.notekea.cards.domain.AnswerCardUseCase
import app.notekea.cards.domain.CardAnswer
import app.notekea.cards.domain.CardChoices
import app.notekea.cards.domain.MakeChoicesUseCase
import app.notekea.cards.domain.ReadDeckUseCase
import app.notekea.cards.domain.ReplaceCardUseCase
import app.notekea.cards.domain.RewriteCardUseCase
import app.notekea.cards.domain.StudyCard
import app.notekea.cards.domain.StudyDecks
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.presentation.BaseViewModel
import co.touchlab.kermit.Severity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

/**
 * The Study tab of the vault at [vaultPath] (4.6): its cards due today, new ones last, one at a time, each answer
 * scheduled in its note ([AnswerCardUseCase]); read only while it shows. With a chat model a card is multiple choice
 * ([MakeChoicesUseCase]), the next made ahead, and a hard one can be written anew ([RewriteCardUseCase]) on request.
 */
class StudyViewModel(
    private val vaultPath: String,
    private val readDeck: ReadDeckUseCase,
    private val answerCard: AnswerCardUseCase,
    private val makeChoices: MakeChoicesUseCase,
    private val rewriteCard: RewriteCardUseCase,
    private val replaceCard: ReplaceCardUseCase,
    private val localCalendar: LocalCalendar,
    private val clock: Clock
) : BaseViewModel<StudyState, StudyIntent, StudyEffect>(initialState = StudyState()) {
    private var notes: Collection<NoteEntry> = emptyList()
    private var loading: Job? = null

    // One answer written at a time: two cards of a note answered quickly would each rewrite the note's old text.
    private val writing = Mutex()

    // Each card's choices, made once by its question and answer: a card read again keeps them.
    private val made = mutableMapOf<Pair<String, String>, Deferred<CardChoices?>>()

    override fun handleIntent(intent: StudyIntent) {
        when (intent) {
            // Read whether the tab shows or not: the rail says how many cards are due.
            is StudyIntent.OnNotesChange -> {
                notes = intent.notes
                load()
            }

            is StudyIntent.OnShownChange -> {
                if (intent.isShown) load()
            }

            StudyIntent.OnReveal -> {
                reduce { it.copy(isShown = it.current != null && it.choices == null) }
            }

            is StudyIntent.OnAnswer -> {
                answer(answer = intent.answer)
            }

            is StudyIntent.OnChoose -> {
                choose(index = intent.index)
            }

            StudyIntent.OnNext -> {
                next()
            }

            StudyIntent.OnRewrite -> {
                rewrite()
            }

            StudyIntent.OnUseRewrite -> {
                useRewrite()
            }

            StudyIntent.OnKeepCard -> {
                reduce { it.copy(rewrite = null, isRewriteFailed = false) }
            }

            is StudyIntent.OnDeckChoose -> {
                reduce {
                    it.copy(
                        deck = intent.folder,
                        reviewed = 0,
                        isShown = false,
                        choices = null,
                        chosen = null
                    )
                }

                load()
            }

            StudyIntent.OnOpenNote -> {
                state.value.current?.let {
                    emit(
                        effect = StudyEffect.OpenNote(path = it.note, line = it.line)
                    )
                }
            }
        }
    }

    // One reading at a time: an older one, ended last, would put back the cards due before.
    private fun load() {
        loading?.cancel()

        loading = launchLogged(message = FAILED_MESSAGE, severity = Severity.Warn) {
            val today = today()

            // After an answer being written, never beside it: read a moment before, the deck still had the card
            // as due and it came back to be answered again (the code review of 2026-11-13).
            val cards = writing.withLock { readDeck(vaultPath = vaultPath, notes = notes) }

            val allDue = cards.filter {
                it.isDue(today = today)
            }.sortedWith(compareBy({ it.isNew }, { it.due }))

            val decks = StudyDecks.of(due = allDue, cards = cards)

            reduce {
                // A deck whose cards are all gone gives way to all of them.
                val deck = it.deck?.takeIf { chosen ->
                    decks.any { d -> d.folder == chosen }
                }

                val due = StudyDecks.inDeck(cards = allDue, deck = deck)

                // The card on screen stays as it is (its answer, its choice) when only another card changed.
                val shown = it.current?.let(::keyOf)
                val isSame = shown != null && due.firstOrNull()?.let(::keyOf) == shown

                it.copy(
                    isLoading = false,
                    due = due,
                    isShown = isSame && it.isShown,
                    choices = if (isSame) it.choices else null,
                    chosen = if (isSame) it.chosen else null,
                    rewrite = if (isSame) it.rewrite else null,
                    isRewriting = isSame && it.isRewriting,
                    isRewriteFailed = isSame && it.isRewriteFailed,
                    total = cards.size,
                    deck = deck,
                    decks = decks,
                    allDue = allDue.size,
                    nextDate = cards
                        .mapNotNull { card -> card.due }
                        .filter { date -> date > today }
                        .minOrNull()
                )
            }

            askCurrent()
        }
    }

    // The current card's choices, made now if they are not yet, and the next card's made meanwhile.
    private fun askCurrent() {
        val current = state.value
        val card = current.current ?: return
        if (current.choices != null || current.isShown) return

        reduce { it.copy(isMakingChoices = true) }

        launchLogged(message = FAILED_MESSAGE, severity = Severity.Warn) {
            val choices = try {
                choicesOf(card = card).await()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                logger.w(throwable = exception) { FAILED_MESSAGE }
                null
            }

            // Choices that could not be made (the model was not ready) are asked again next time, not kept as none.
            if (choices == null) made.remove(key = keyOf(card = card))

            reduce {
                val isStill = it.current?.let(::keyOf) == keyOf(card = card) && !it.isShown

                it.copy(
                    isMakingChoices = false,
                    choices = if (isStill) choices else it.choices
                )
            }

            state
                .value
                .due
                .getOrNull(index = 1)
                ?.let { choicesOf(card = it) }
        }
    }

    private fun choicesOf(card: StudyCard): Deferred<CardChoices?> = made
        .getOrPut(key = keyOf(card = card)) {
            viewModelScope.async { makeChoices(card = card) }
        }

    private fun choose(index: Int) {
        reduce {
            val choices = it.choices

            if (choices == null ||
                it.chosen != null ||
                index !in choices.options.indices
            ) {
                it
            } else {
                it.copy(chosen = index, isShown = true)
            }
        }
    }

    private fun next() {
        val current = state.value
        val chosen = current.chosen ?: return
        val isCorrect = current.choices?.isCorrect(chosen = chosen) == true
        answer(answer = if (isCorrect) CardAnswer.GOOD else CardAnswer.HARD)
    }

    private fun answer(answer: CardAnswer) {
        val card = state.value.current ?: return
        val isAnswerShown = state.value.isShown
        if (!isAnswerShown) return

        made.remove(key = keyOf(card = card))

        reduce {
            it.copy(
                due = it.due.drop(n = 1),
                isShown = false,
                choices = null,
                chosen = null,
                rewrite = null,
                isRewriting = false,
                isRewriteFailed = false,
                reviewed = it.reviewed + 1
            )
        }

        askCurrent()

        launchLogged(message = FAILED_MESSAGE, severity = Severity.Warn) {
            val answered = writing.withLock {
                answerCard(vaultPath = vaultPath, card = card, answer = answer, today = today())
            }

            // The code review of 2026-11-22: without the text before, unsaved edits took the schedule out again.
            if (answered != null) {
                emit(
                    effect = StudyEffect.NoteRewritten(
                        path = card.note,
                        original = answered.original
                    )
                )
            }

            reduce { current ->
                val next = listOfNotNull(current.nextDate, answered?.card?.due).minOrNull()
                current.copy(nextDate = next)
            }
        }
    }

    // The hard card shown written anew; what comes back is kept only while that card still shows.
    private fun rewrite() {
        val current = state.value
        val card = current.current ?: return

        if (!card.isStruggling ||
            current.isRewriting ||
            current.rewrite != null
        ) {
            return
        }

        reduce { it.copy(isRewriting = true, isRewriteFailed = false) }

        launchLogged(message = FAILED_MESSAGE, severity = Severity.Warn) {
            val written = try {
                rewriteCard(card = card)
            } finally {
                reduce { it.copy(isRewriting = false) }
            }

            reduce {
                val isStill = it.current?.let(::keyOf) == keyOf(card = card)

                if (isStill) {
                    it.copy(
                        rewrite = written,
                        isRewriteFailed = written == null
                    )
                } else {
                    it
                }
            }
        }
    }

    // The new wording written over the card in its note, and asked at once as the new card it now is.
    private fun useRewrite() {
        val card = state.value.current ?: return
        val with = state.value.rewrite ?: return

        launchLogged(message = FAILED_MESSAGE, severity = Severity.Warn) {
            val replaced = writing.withLock {
                replaceCard(vaultPath = vaultPath, card = card, with = with)
            } ?: return@launchLogged

            made.remove(key = keyOf(card = card))

            emit(
                effect = StudyEffect.NoteRewritten(path = card.note, original = replaced.original)
            )

            reduce {
                val isStill = it.current?.let(::keyOf) == keyOf(card = card)
                if (!isStill) return@reduce it

                it.copy(
                    due = listOf(replaced.card) + it.due.drop(n = 1),
                    isShown = false,
                    choices = null,
                    chosen = null,
                    rewrite = null,
                    isRewriteFailed = false
                )
            }

            askCurrent()
        }
    }

    // A card is the same card while its question and answer are, whatever its schedule says.
    private fun keyOf(card: StudyCard): Pair<String, String> = card.question to card.answer

    private fun today(): CalendarDate = CalendarDate.today(
        localCalendar = localCalendar,
        clock = clock
    )

    private companion object {
        const val FAILED_MESSAGE = "The study cards could not be read or scheduled"
    }
}
