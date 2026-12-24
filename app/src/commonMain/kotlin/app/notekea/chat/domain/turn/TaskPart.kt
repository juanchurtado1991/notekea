package app.notekea.chat.domain.turn

/** What was said after a task's first message, with its [text] as the model reads it. */
sealed interface TaskPart {
    val text: String

    /** A message that only goes on with what is before it: "créala". */
    data class GoesOn(val message: String) : TaskPart {
        override val text: String get() = "$GOING_ON$message"
    }

    /** What the person answered to a [question] back, asked with [options] to choose, if any. */
    data class Answered(
        val question: String,
        val answer: String,
        val options: List<String> = emptyList()
    ) : TaskPart {
        override val text: String get() = "$ASKED$question$ANSWERS$answer"
    }

    companion object {
        private const val GOING_ON = "\n\nGoing on with it: "
        private const val ASKED = "\n\nAsked back: "
        private const val ANSWERS = "\nThe person answers: "

        /** The answers to what was asked back in [task], a task's whole text, the oldest first. */
        fun answersIn(task: String): List<String> = task
            .split(ANSWERS)
            .drop(n = 1)
            .map { it.substringBefore(ASKED).substringBefore(GOING_ON) }

        /** Those of [answersIn] to what was asked back of the newest message. */
        fun newestAnswersIn(task: String): List<String> = answersIn(newestIn(task))

        /** What [task], a task's whole text, holds before its newest message; empty when it goes on with none. */
        fun earlierIn(task: String): String = task.substringBeforeLast(GOING_ON, "")

        /** The newest message of [task], a task's whole text, with the answers to what was asked back of it. */
        fun newestIn(task: String): String = task.substringAfterLast(GOING_ON)
    }
}
