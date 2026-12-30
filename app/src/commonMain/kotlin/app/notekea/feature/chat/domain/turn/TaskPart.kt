package app.notekea.feature.chat.domain.turn

sealed interface TaskPart {
    val text: String

    data class GoesOn(
        val message: String,
        val pages: List<String> = emptyList(),
        val pasted: List<String>? = null
    ) : TaskPart {
        val words: String get() = "$GOING_ON$message"

        override val text: String get() = words + listed(pages)
    }

    data class Answered(
        val question: String,
        val answer: String,
        val options: List<String> = emptyList(),
        val chosen: Chosen? = null,
        val offered: List<Chosen> = emptyList()
    ) : TaskPart {
        override val text: String get() = "$ASKED$question$ANSWERS$answer"

        val isTyped: Boolean get() = options.isNotEmpty() && answer !in options
    }

    companion object {
        private const val GOING_ON = "\n\nGoing on with it: "
        private const val ASKED = "\n\nAsked back: "
        private const val ANSWERS = "\nThe person answers: "

        fun listed(pages: List<String>): String = if (pages.isEmpty()) "" else pages.joinToString("\n", "\n\n")
    }
}
