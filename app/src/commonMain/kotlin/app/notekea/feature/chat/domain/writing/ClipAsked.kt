package app.notekea.feature.chat.domain.writing

data class ClipAsked(
    val isOnly: Boolean = false,
    val isSection: Boolean = false,
    val isEvery: Boolean = false,
    val isCounted: Boolean = false,
    val depth: Int = 1
) {
    companion object {
        const val FULL_DEPTH = 8
    }
}
