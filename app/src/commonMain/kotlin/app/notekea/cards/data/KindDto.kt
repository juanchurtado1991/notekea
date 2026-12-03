package app.notekea.cards.data

import com.ghost.serialization.annotations.GhostSerialization

/** What kind of thing a card asks, as the model writes it. */
@GhostSerialization
data class KindDto(val kind: String = "")
