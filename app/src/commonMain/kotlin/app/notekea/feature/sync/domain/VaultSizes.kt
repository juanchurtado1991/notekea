package app.notekea.feature.sync.domain

fun interface VaultSizes {
    suspend fun bytesOf(vaultPath: String): Long
}
