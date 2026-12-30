package app.notekea.feature.chat.domain.frame

internal data class FrameCountReply(
    val count: FrameCount,
    val words: String,
    val which: String,
    val isItem: Boolean,
    val isNew: Boolean = false,
    val named: String? = null,
    val isChange: Boolean = false,
    val same: SameWords = SameWords.UNKNOWN
) {
    val isPointed: Boolean = named?.isBlank() == true

    val name: String = named
        .orEmpty()
        .split(' ')
        .filter { it.isNotEmpty() && words.contains(it, true) }
        .joinToString(" ")
        .ifEmpty { if (isPointed) "" else words }

    val isOfNote: Boolean = !isNew || name != words
}
