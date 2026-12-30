package app.notekea.sync.domain

fun interface VaultSyncs {
    fun of(vaultPath: String): VaultSync
}
