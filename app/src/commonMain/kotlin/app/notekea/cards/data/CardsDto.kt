package app.notekea.cards.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class CardsDto(val cards: List<CardDto> = emptyList())
