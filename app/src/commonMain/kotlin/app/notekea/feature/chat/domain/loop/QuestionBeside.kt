package app.notekea.feature.chat.domain.loop

import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.understand.WorkKind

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
