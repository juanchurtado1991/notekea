package app.notekea.vault.domain

import kotlin.time.Instant

data class RecentVault(
    val path: String,
    val lastOpenedAt: Instant
)
