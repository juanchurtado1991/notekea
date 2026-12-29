package app.notekea.chat.domain.turn

/** What was said after a task's first message, with its [text] as the model reads it. */
sealed interface TaskPart {
    val text: String

    /** A message that only goes on with what is before it, "créala", and the [pages] ticked under its answer. */
    data class GoesOn(val message: String, val pages: List<String> = emptyList()) : TaskPart {
        /** Its [text] without the [pages]. */
        val words: String get() = "$GOING_ON$message"

        override val text: String get() = words + listed(pages)
    }

    /**
     * What the person answered to a [question] back, asked with [options] to choose, if any, those of a note or a line
     * of one standing for what is [offered]; [chosen] is what the option they took stands for, null for words of their
     * own.
     */
    data class Answered(
        val question: String,
        val answer: String,
        val options: List<String> = emptyList(),
        val chosen: Chosen? = null,
        val offered: List<Chosen> = emptyList()
    ) : TaskPart {
        override val text: String get() = "$ASKED$question$ANSWERS$answer"

        /** Whether it is words of their own where options were offered. */
        val isTyped: Boolean get() = options.isNotEmpty() && answer !in options
    }

    companion object {
        private const val GOING_ON = "\n\nGoing on with it: "
        private const val ASKED = "\n\nAsked back: "
        private const val ANSWERS = "\nThe person answers: "

        /** The [pages] ticked under an answer, as the model reads them under its request. */
        fun listed(pages: List<String>): String = if (pages.isEmpty()) "" else pages.joinToString("\n", "\n\n")
    }
}
