package app.notekea.core.logging.domain

interface LogStore {
    /** Oldest first, across the rotated files. */
    suspend fun recentLines(count: Int): List<String>
}
