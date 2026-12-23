package app.notekea.chat.domain.turn

/** What was said after a task's first message, with its [text] as the model reads it. */
sealed interface TaskPart {
    val text: String

    /** A message that only goes on with what is before it: "créala". */
    data class GoesOn(val message: String) : TaskPart {
        override val text: String get() = "$GOING_ON$message"
    }

    /** What the person answered to a [question] back. */
    data class Answered(val question: String, val answer: String) : TaskPart {
        override val text: String get() = "$ASKED$question$ANSWERS$answer"
    }

    companion object {
        private const val GOING_ON = "\n\nGoing on with it: "
        private const val ASKED = "\n\nAsked back: "
        private const val ANSWERS = "\nThe person answers: "

        /** The answers to what was asked back of the newest message of [task], a task's whole text. */
        fun answersIn(task: String): List<String> = task
            .substringAfterLast(GOING_ON)
            .split(ANSWERS)
            .drop(n = 1)
            .map { it.substringBefore(ASKED) }
    }
}
