package app.notekea.feature.vault.domain.recent

import kotlin.time.Instant

data class RecentVault(val path: String, val lastOpenedAt: Instant)
