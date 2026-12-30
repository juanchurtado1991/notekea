package app.notekea.feature.cards.presentation

import app.notekea.feature.cards.domain.making.CardChoices
import app.notekea.feature.cards.domain.making.ProposedCard

data class ShownCard(
    val isAnswerShown: Boolean = false,
    val choices: CardChoices? = null,
    val chosen: Int? = null,
    val isMakingChoices: Boolean = false,
    val rewrite: ProposedCard? = null,
    val isRewriting: Boolean = false,
    val isRewriteFailed: Boolean = false
)
