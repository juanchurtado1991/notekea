package app.notekea.cards.presentation

import app.notekea.cards.domain.CardChoices
import app.notekea.cards.domain.ProposedCard

data class ShownCard(
    val isAnswerShown: Boolean = false,
    val choices: CardChoices? = null,
    val chosen: Int? = null,
    val isMakingChoices: Boolean = false,
    val rewrite: ProposedCard? = null,
    val isRewriting: Boolean = false,
    val isRewriteFailed: Boolean = false
)
