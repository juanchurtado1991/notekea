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

        // What is asked of the web is itself something to answer: there, and in work that changes no note, only a mark
        // says that something else is asked.
        val isChange = context.routed == WorkKind.WRITE || context.routed == WorkKind.ORGANIZE
        val isOfWeb = context.reading?.isWeb == true
        if ((!isChange || isOfWeb) && said.none { it in MARKS }) return false

        return !context.wordsFor(WordsQuestions.QUESTION, said).isNullOrEmpty()
    }

    // A question's mark in the scripts that write it otherwise as well.
    private const val MARKS = "?？؟"
}
