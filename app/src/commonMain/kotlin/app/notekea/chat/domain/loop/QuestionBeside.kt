package app.notekea.chat.domain.loop

import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.domain.markdown.MarkdownPatterns

/** A question beside changes, "cuánta agua llevan? y cambia el reposo": it is answered with them. */
internal object QuestionBeside {
    /** Whether the newest message of [context]'s task has one; a question alone has nothing beside it. */
    suspend fun isIn(context: ToolContext): Boolean {
        if (context.routed == WorkKind.ASK) return false

        // Without its addresses, whose "?" asks nothing.
        val said = context.task.newest.words
            .replace(MarkdownPatterns.WEB_ADDRESS, "")

        return !context.wordsFor(WordsQuestions.QUESTION, said).isNullOrEmpty()
    }
}
