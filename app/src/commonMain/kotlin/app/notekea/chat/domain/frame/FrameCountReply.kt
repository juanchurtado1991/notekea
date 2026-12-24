package app.notekea.chat.domain.frame

/**
 * The frame's first answer: how many things a task means, its own [words] for them, [which] of those so named ("the one
 * from the chess club"), whether the one is an item inside a note ([isItem]), and whether the request only points at
 * its note, naming none ([isPointed]: "that note").
 */
internal data class FrameCountReply(
    val count: FrameCount,
    val words: String,
    val which: String,
    val isItem: Boolean,
    val isNew: Boolean = false,
    val isPointed: Boolean = false
)
