package app.notekea.cards.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class ChoicesJson(val wrong: List<String> = emptyList())
