package app.notekea.feature.cards.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class ChoicesJson(val wrong: List<String> = emptyList())
