package app.notekea.chat.domain.answer

import app.notekea.chat.domain.prompt.OverviewKind

internal data class VaultAsk(val kinds: List<OverviewKind>, val folder: String? = null)
