package app.notekea.chat.domain.turn

/** What was said after a task's first message, with its [text] as the model reads it. */
sealed interface TaskPart {
    val text: String

    /** A message that only goes on with what is before it: "créala". */
    data class GoesOn(val message: String) : TaskPart {
        override val text: String get() = "$GOING_ON$message"
    }

    /**
     * What the person answered to a [question] back, asked with [options] to choose, if any; [chosen] is
     * what the option they took stands for, null for words of their own.
     */
    data class Answered(
        val question: String,
        val answer: String,
        val options: List<String> = emptyList(),
        val chosen: Chosen? = null
    ) : TaskPart {
        override val text: String get() = "$ASKED$question$ANSWERS$answer"

        /** Whether it is words of their own where options were offered. */
        val isTyped: Boolean get() = options.isNotEmpty() && answer !in options

        /**
         * Whether what [names] looks for is the person's: their answer names it, or the question they took an option of
         * does and no option names it, so "For May 8?" is answered "Yes".
         */
        fun accepts(names: (String) -> Boolean): Boolean =
            names(answer) || (!isTyped && names(question) && options.none(names))
    }

    companion object {
        private const val GOING_ON = "\n\nGoing on with it: "
        private const val ASKED = "\n\nAsked back: "
        private const val ANSWERS = "\nThe person answers: "
    }
}
