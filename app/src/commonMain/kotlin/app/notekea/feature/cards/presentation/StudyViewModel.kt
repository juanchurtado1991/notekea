package app.notekea.feature.cards.presentation

import androidx.lifecycle.viewModelScope
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.LocalCalendar
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.ui.mvi.BaseViewModel
import app.notekea.feature.cards.domain.changing.ReplaceCardUseCase
import app.notekea.feature.cards.domain.changing.RewriteCardUseCase
import app.notekea.feature.cards.domain.making.CardChoices
import app.notekea.feature.cards.domain.making.MakeChoicesUseCase
import app.notekea.feature.cards.domain.study.AnswerCardUseCase
import app.notekea.feature.cards.domain.study.CardAnswer
import app.notekea.feature.cards.domain.study.ReadDeckUseCase
import app.notekea.feature.cards.domain.study.StudyCard
import app.notekea.feature.cards.domain.study.StudyDecks
import co.touchlab.kermit.Severity
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class StudyViewModel(
    private val vaultPath: String,
    private val readDeck: ReadDeckUseCase,
    private val answerCard: AnswerCardUseCase,
    private val makeChoices: MakeChoicesUseCase,
    private val rewriteCard: RewriteCardUseCase,
    private val replaceCard: ReplaceCardUseCase,
    private val localCalendar: LocalCalendar,
    private val clock: Clock
) : BaseViewModel<StudyState, StudyIntent, StudyEffect>(StudyState()) {
    private var notes: Collection<NoteEntry> = emptyList()
    private var loading: Job? = null

    // One write at a time: two quick answers on one note would each rewrite its old text.
    private val writing = Mutex()

    private val made = mutableMapOf<Pair<String, String>, Deferred<CardChoices?>>()

    override fun handleIntent(intent: StudyIntent) {
        when (intent) {
            is StudyIntent.OnNotesChange -> {
                notes = intent.notes
                load()
            }

            is StudyIntent.OnShownChange -> {
                if (intent.isShown) load()
            }

            StudyIntent.OnReveal -> {
                if (state.value.current != null) reduceShown { it.copy(isAnswerShown = it.choices == null) }
            }

            is StudyIntent.OnAnswer -> {
                answer(intent.answer)
            }

            is StudyIntent.OnChoose -> {
                choose(intent.index)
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
                reduceShown { it.copy(rewrite = null, isRewriteFailed = false) }
            }

            is StudyIntent.OnDeckChoose -> {
                reduce { it.copy(deck = intent.folder, reviewed = 0, shown = ShownCard()) }
                load()
            }

            StudyIntent.OnOpenNote -> {
                state.value.current?.let {
                    emit(StudyEffect.OpenNote(it.note, it.line))
                }
            }
        }
    }

    private fun load() {
        loading?.cancel()

        loading = launchLogged(FAILED_MESSAGE, Severity.Warn) {
            val today = CalendarDate.today(localCalendar, clock)

            // Read after pending writes, or the answered card is read as still due and comes back.
            val cards = writing.withLock { readDeck(vaultPath, notes) }

            val allDue = cards
                .filter {
                    it.isDue(today)
                }.sortedWith(compareBy({ it.isNew }, { it.due }))

            val decks = StudyDecks.of(allDue, cards)

            reduce {
                val deck = it.deck?.takeIf { chosen ->
                    decks.any { d -> d.folder == chosen }
                }

                val due = StudyDecks.inDeck(allDue, deck)

                val current = it.current?.let(::keyOf)
                val isSame = current != null && due.firstOrNull()?.let(::keyOf) == current

                it.copy(
                    false,
                    due,
                    if (isSame) it.shown else ShownCard(),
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

    private fun askCurrent() {
        val card = state.value.current ?: return
        val shown = state.value.shown
        if (shown.choices != null || shown.isAnswerShown) return

        reduceShown { it.copy(isMakingChoices = true) }

        launchLogged(FAILED_MESSAGE, Severity.Warn) {
            val choices = try {
                choicesOf(card).await()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                logger.w(exception) { FAILED_MESSAGE }
                null
            }

            // Failed choices are not cached, so they are asked again next time.
            if (choices == null) made.remove(keyOf(card))

            reduceShown(card) {
                it.copy(isMakingChoices = false, choices = if (it.isAnswerShown) it.choices else choices)
            }

            state
                .value
                .due
                .getOrNull(1)
                ?.let { choicesOf(it) }
        }
    }

    private fun choicesOf(card: StudyCard): Deferred<CardChoices?> = made
        .getOrPut(keyOf(card)) {
            viewModelScope.async { makeChoices(card) }
        }

    private fun choose(index: Int) {
        reduceShown {
            val choices = it.choices

            if (choices == null ||
                it.chosen != null ||
                index !in choices.options.indices
            ) {
                it
            } else {
                it.copy(chosen = index, isAnswerShown = true)
            }
        }
    }

    private fun next() {
        val shown = state.value.shown
        val chosen = shown.chosen ?: return
        val isCorrect = shown.choices?.isCorrect(chosen = chosen) == true
        answer(if (isCorrect) CardAnswer.GOOD else CardAnswer.HARD)
    }

    private fun answer(answer: CardAnswer) {
        val card = state.value.current ?: return
        if (!state.value.shown.isAnswerShown) return

        made.remove(keyOf(card))

        reduce {
            it.copy(
                due = it.due.drop(1),
                shown = ShownCard(),
                reviewed = it.reviewed + 1,
                hasFailed = false
            )
        }

        askCurrent()

        write {
            val answered = writing.withLock {
                answerCard(vaultPath, card, answer, CalendarDate.today(localCalendar, clock))
            }

            if (answered == null) {
                reduce { it.copy(reviewed = (it.reviewed - 1).coerceAtLeast(0)) }
                return@write notWritten()
            }

            emit(StudyEffect.NoteRewritten(card.note))

            reduce { current ->
                val next = listOfNotNull(current.nextDate, answered.due).minOrNull()
                current.copy(nextDate = next)
            }
        }
    }

    // A read begun before a write is restarted, or it would bring back the old card.
    private fun write(change: suspend () -> Unit) {
        launchLogged(FAILED_MESSAGE, Severity.Warn) { change() }
        if (loading?.isActive == true) load()
    }

    private fun notWritten() {
        reduce { it.copy(hasFailed = true) }
        load()
    }

    private fun rewrite() {
        val card = state.value.current ?: return
        val shown = state.value.shown
        if (!card.isStruggling || shown.isRewriting || shown.rewrite != null) return

        reduceShown { it.copy(isRewriting = true, isRewriteFailed = false) }

        launchLogged(FAILED_MESSAGE, Severity.Warn) {
            val written = try {
                rewriteCard(card)
            } finally {
                reduceShown(card) { it.copy(isRewriting = false) }
            }

            reduceShown(card) { it.copy(rewrite = written, isRewriteFailed = written == null) }
        }
    }

    private fun useRewrite() {
        val card = state.value.current ?: return
        val with = state.value.shown.rewrite ?: return
        reduce { it.copy(hasFailed = false) }

        write {
            val replaced = writing.withLock {
                replaceCard(vaultPath, card, with)
            } ?: return@write notWritten()

            made.remove(keyOf(card))

            emit(StudyEffect.NoteRewritten(card.note))

            reduce {
                if (!isCurrent(it, card)) return@reduce it
                it.copy(due = listOf(replaced) + it.due.drop(1), shown = ShownCard())
            }

            askCurrent()
        }
    }

    private fun reduceShown(change: (ShownCard) -> ShownCard) = reduce { it.copy(shown = change(it.shown)) }

    private fun reduceShown(card: StudyCard, change: (ShownCard) -> ShownCard) = reduce {
        if (isCurrent(it, card)) it.copy(shown = change(it.shown)) else it
    }

    private fun isCurrent(state: StudyState, card: StudyCard) = state.current?.let(::keyOf) == keyOf(card)

    private fun keyOf(card: StudyCard): Pair<String, String> = card.question to card.answer

    private companion object {
        const val FAILED_MESSAGE = "The study cards could not be read or scheduled"
    }
}
