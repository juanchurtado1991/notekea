package app.notekea.core.preferences.domain

/** [asksBeforePages]: whether the chat asks before reading the pages a search found. */
data class AppPreferences(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val opensLastVault: Boolean = true,
    val textSize: Int = DEFAULT_TEXT_SIZE,
    val lineWidth: LineWidth = LineWidth.WIDE,
    val hasSeenWelcome: Boolean = false,
    val webUpdate: WebUpdateEvery = WebUpdateEvery.NEVER,
    val chatMemory: Boolean = true,
    val asksBeforePages: Boolean = false
) {
    companion object {
        const val DEFAULT_TEXT_SIZE = 16
        val TEXT_SIZES = listOf(13, 14, 15, 16, 17, 18, 20, 22)
    }
}
