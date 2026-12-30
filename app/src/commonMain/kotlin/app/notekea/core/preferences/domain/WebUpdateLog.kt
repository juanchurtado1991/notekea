package app.notekea.core.preferences.domain

interface WebUpdateLog {
    suspend fun lastDay(vaultPath: String): Long?

    suspend fun mark(vaultPath: String, day: Long)
}
