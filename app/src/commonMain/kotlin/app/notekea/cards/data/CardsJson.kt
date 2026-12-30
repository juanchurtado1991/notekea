package app.notekea.cards.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class CardsJson(val cards: List<CardJson> = emptyList())
