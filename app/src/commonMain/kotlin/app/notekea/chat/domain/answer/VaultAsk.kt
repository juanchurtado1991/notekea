package app.notekea.chat.domain.answer

import app.notekea.chat.domain.prompt.OverviewKind

/** What a message asks of the whole vault: its [kinds], and the one [folder] it asks to lay out, null for all. */
internal data class VaultAsk(
    val kinds: List<OverviewKind>,
    val folder: String? = null
)
