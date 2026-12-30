package app.notekea.feature.sync.domain

import kotlinx.coroutines.flow.Flow

fun interface VaultEdits {
    fun of(vaultPath: String): Flow<Unit>
}
