package app.notekea.sync.domain

fun interface VaultSizes {
    suspend fun bytesOf(vaultPath: String): Long
}
