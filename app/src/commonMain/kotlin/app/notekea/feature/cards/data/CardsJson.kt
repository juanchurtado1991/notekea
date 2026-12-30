package app.notekea.feature.cards.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class CardsJson(val cards: List<CardJson> = emptyList())
