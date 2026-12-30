package app.notekea.feature.cards.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class WorthJson(val language: String = "", val lines: List<Int> = emptyList())
