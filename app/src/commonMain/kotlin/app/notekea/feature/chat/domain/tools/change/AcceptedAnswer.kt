package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.turn.TaskPart

/** The chat's question alone proves nothing: "No" answers it too. */
internal object AcceptedAnswer {
    suspend fun isOf(context: ToolContext, names: (String) -> Boolean): Boolean = context.task.after
        .filterIsInstance<TaskPart.Answered>()
        .any { asked ->
            val isPut = names(asked.question) && asked.options.none(names)
            names(asked.answer) || (isPut && isYes(asked, context))
        }

    /** A yes with more words is a condition: "yes, but without the name". */
    suspend fun isOnlyYes(asked: TaskPart.Answered, context: ToolContext): Boolean =
        yesOf(asked, context)?.let { TextFolder.missingIn(it, asked.answer).isEmpty() } == true

    private suspend fun isYes(asked: TaskPart.Answered, context: ToolContext): Boolean = yesOf(asked, context) != null

    private suspend fun yesOf(asked: TaskPart.Answered, context: ToolContext): String? = context
        .wordsFor(WordsQuestions.ACCEPTED, "${asked.question}\n${asked.answer}")
        ?.takeIf { it.isNotEmpty() && TextFolder.fold(it) in TextFolder.fold(asked.answer) }
}
