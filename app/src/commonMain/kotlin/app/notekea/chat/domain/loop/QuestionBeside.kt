package app.notekea.chat.domain.loop

import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.domain.markdown.MarkdownPatterns

internal object QuestionBeside {
    suspend fun isIn(context: ToolContext): Boolean {
        if (context.routed == WorkKind.ASK) return false

        val said = context.task.newest.words
            .replace(MarkdownPatterns.WEB_ADDRESS, "")

        val isChange = context.routed == WorkKind.WRITE || context.routed == WorkKind.ORGANIZE
        val isOfWeb = context.reading?.isWeb == true
        if ((!isChange || isOfWeb) && said.none { it in MARKS }) return false

        return !context.wordsFor(WordsQuestions.QUESTION, said).isNullOrEmpty()
    }

    private const val MARKS = "?？؟"
}
