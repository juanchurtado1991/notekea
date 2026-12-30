package app.notekea.core.logging.domain

class FakeLogStore(private val lines: List<String> = emptyList()) : LogStore {
    override suspend fun recentLines(count: Int): List<String> = lines.takeLast(count)
}
