package app.notekea.feature.chat.domain.answer

import app.notekea.feature.chat.domain.prompt.OverviewKind

internal data class VaultAsk(val kinds: List<OverviewKind>, val folder: String? = null)
