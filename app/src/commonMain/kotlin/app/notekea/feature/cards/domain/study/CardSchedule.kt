package app.notekea.feature.cards.domain.study

import app.notekea.core.common.time.CalendarDate
import kotlin.math.roundToInt

object CardSchedule {
    const val START_EASE = 250
    private const val MIN_EASE = 130
    private const val EASE_STEP = 20

    private const val HARD_ANSWERS = 4
    const val STRUGGLING_EASE = START_EASE - HARD_ANSWERS * EASE_STEP
    private const val EASY_BONUS = 1.3
    private const val PERCENT = 100.0
    private val FIRST = mapOf(CardAnswer.HARD to 1, CardAnswer.GOOD to 3, CardAnswer.EASY to 4)

    fun after(card: StudyCard, answer: CardAnswer, today: CalendarDate): StudyCard {
        val ease = when (answer) {
            CardAnswer.HARD -> (card.ease - EASE_STEP).coerceAtLeast(MIN_EASE)
            CardAnswer.GOOD -> card.ease
            CardAnswer.EASY -> card.ease + EASE_STEP
        }

        val interval = if (card.isNew) {
            FIRST.getValue(answer)
        } else {
            when (answer) {
                CardAnswer.HARD -> card.interval * 0.5
                CardAnswer.GOOD -> card.interval * card.ease / PERCENT
                CardAnswer.EASY -> card.interval * card.ease / PERCENT * EASY_BONUS
            }.roundToInt().coerceAtLeast(1)
        }

        return card.copy(
            due = today.plusDays(interval.toLong()),
            interval = interval,
            ease = ease
        )
    }
}
