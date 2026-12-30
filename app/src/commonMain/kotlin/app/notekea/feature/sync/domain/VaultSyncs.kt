package app.notekea.feature.sync.domain

fun interface VaultSyncs {
    fun of(vaultPath: String): VaultSync
}
