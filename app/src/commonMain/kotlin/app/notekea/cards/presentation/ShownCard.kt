package app.notekea.cards.presentation

import app.notekea.cards.domain.CardChoices
import app.notekea.cards.domain.ProposedCard

/**
 * How far the card on screen is: with a chat model its [choices] and the one [chosen], and for a hard card a new
 * wording ([rewrite], written while [isRewriting]) or none found ([isRewriteFailed]). A new card starts it again.
 */
data class ShownCard(
    val isAnswerShown: Boolean = false,
    val choices: CardChoices? = null,
    val chosen: Int? = null,
    val isMakingChoices: Boolean = false,
    val rewrite: ProposedCard? = null,
    val isRewriting: Boolean = false,
    val isRewriteFailed: Boolean = false
)
