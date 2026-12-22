package app.notekea.chat.domain.turn

/** What was said after a task's first message, with its [text] as the model reads it. */
sealed interface TaskPart {
    val text: String

    /** A message that only goes on with what is before it: "créala". */
    data class GoesOn(val message: String) : TaskPart {
        override val text: String get() = "\n\nGoing on with it: $message"
    }

    /** What the person answered to a [question] back. */
    data class Answered(val question: String, val answer: String) : TaskPart {
        override val text: String get() = "\n\nAsked back: $question\nThe person answers: $answer"
    }
}
