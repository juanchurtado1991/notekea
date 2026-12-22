package app.notekea.core.preferences.domain

/** The day each vault's web sources were last updated automatically, so the next update waits its turn. */
interface WebUpdateLog {
    /** Days since 1970; null when there was none. */
    suspend fun lastDay(vaultPath: String): Long?

    suspend fun mark(vaultPath: String, day: Long)
}
