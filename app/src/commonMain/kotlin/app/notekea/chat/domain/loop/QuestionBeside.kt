package app.notekea.chat.domain.loop

import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.domain.markdown.MarkdownPatterns

/** A question beside changes, "cuánta agua llevan? y cambia el reposo": it is answered with them. */
internal object QuestionBeside {
    /** Whether the newest message of [context]'s task has one; a question alone has nothing beside it. */
    suspend fun isIn(context: ToolContext): Boolean {
        val newest = PastedText.newestOf(context.task)

        // Without its addresses, whose "?" asks nothing.
        val said = PastedText.wordsOf(request = newest).replace(MarkdownPatterns.WEB_ADDRESS, "")

        val isChange = context.routed != WorkKind.ASK

        val isMarked = said.any {
            it in MARKS
        }

        if (!isChange || !isMarked) return false
        return !context.wordsFor(WordsQuestions.QUESTION, said).isNullOrEmpty()
    }

    // A question's mark in the scripts that write it otherwise as well.
    private const val MARKS = "?？؟"
}
