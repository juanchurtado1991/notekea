package app.notekea.core.preferences.domain

/** [WebUpdateLog] in memory: the last day of each vault's update, in [days]. */
class FakeWebUpdateLog : WebUpdateLog {
    val days = mutableMapOf<String, Long>()

    override suspend fun lastDay(vaultPath: String): Long? = days[vaultPath]

    override suspend fun mark(vaultPath: String, day: Long) {
        days[vaultPath] = day
    }
}
