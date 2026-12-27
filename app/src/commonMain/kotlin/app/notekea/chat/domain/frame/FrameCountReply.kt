package app.notekea.chat.domain.frame

/**
 * The frame's first answer: how many things a task means, its own [words] for them, [which] of those so named ("the one
 * from the chess club"), whether the one is an item inside a note ([isItem]), and whether it changes it ([isChange]):
 * of a question no line is left open, as it may add them up. Two more are known later: [named], the [words] without one
 * that only says it is a note, null when it was not asked or not read ([FrameQuestions.calledOf]); and [same], what is
 * known of its words that a note's name writes only alike ([NoteForms]).
 */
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
    /** Whether the request only points at its note, giving no name for it: "that note". */
    val isPointed: Boolean = named?.isBlank() == true

    /** What the thing is called, "the shed" for "the shed note": only the [words] themselves, all when none is left. */
    val name: String = named
        .orEmpty()
        .split(' ')
        .filter { it.isNotEmpty() && words.contains(it, true) }
        .joinToString(" ")
        .ifEmpty { if (isPointed) "" else words }

    /** Whether the [words] name a note there is: all but for a thing to add, "a task", unless they say it is a note. */
    val isOfNote: Boolean = !isNew || name != words
}
