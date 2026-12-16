package app.notekea.chat.domain.loop.steps

import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.words.WordsQuestions

/** A question beside changes, "cuánta agua llevan? y cambia el reposo": it is answered with them. */
internal object QuestionBeside {
    /** Whether the newest message of [context]'s task has one; a question alone has nothing beside it. */
    suspend fun isIn(context: ToolContext): Boolean {
        val newest = context.task.substringAfterLast(delimiter = PastedText.GOES_ON)

        // Without its addresses, whose "?" asks nothing.
        val said = PastedText.wordsOf(request = newest).replace(regex = ADDRESS, replacement = "")

        val isChange = context.routed != WorkKind.ASK

        val isMarked = said.any {
            it in MARKS
        }

        if (!isChange || !isMarked) return false
        return !context.wordsFor(question = WordsQuestions.QUESTION, text = said).isNullOrEmpty()
    }

    private val ADDRESS = Regex(pattern = "https?://\\S+")

    // A question's mark in the scripts that write it otherwise as well.
    private const val MARKS = "?？؟"
}
