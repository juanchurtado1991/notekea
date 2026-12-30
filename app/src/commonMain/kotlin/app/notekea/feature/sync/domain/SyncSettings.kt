package app.notekea.feature.sync.domain

/** With isAuto it commits 10 s after the last change, and pulls on open and every intervalMinutes. */
data class SyncSettings(
    val remoteUrl: String,
    val isAuto: Boolean = true,
    val intervalMinutes: Int = DEFAULT_INTERVAL_MINUTES
) {
    companion object {
        const val DEFAULT_INTERVAL_MINUTES = 5
        val INTERVALS = listOf(1, 5, 15, 30)
    }
}
