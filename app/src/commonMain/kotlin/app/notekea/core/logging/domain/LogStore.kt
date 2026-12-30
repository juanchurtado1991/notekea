package app.notekea.core.logging.domain

interface LogStore {
    suspend fun recentLines(count: Int): List<String>
}
