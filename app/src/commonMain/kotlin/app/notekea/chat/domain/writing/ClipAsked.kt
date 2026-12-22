package app.notekea.chat.domain.writing

/**
 * Which pages a clip request asks for: [isOnly] that page, [isSection] the pages it links to, [depth] levels deep;
 * neither, and the chat asks. [isEvery] of them, not only the closest, and [isCounted] first.
 */
data class ClipAsked(
    val isOnly: Boolean = false,
    val isSection: Boolean = false,
    val isEvery: Boolean = false,
    val isCounted: Boolean = false,
    val depth: Int = 1
) {
    companion object {
        /** As many levels as the whole documentation follows. */
        const val FULL_DEPTH = 8
    }
}
