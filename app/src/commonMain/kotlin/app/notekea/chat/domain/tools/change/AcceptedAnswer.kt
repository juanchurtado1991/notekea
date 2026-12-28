package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.turn.TaskPart
import app.notekea.core.notes.domain.TextFolder

/** What the person made theirs when asked back. The chat's question alone proves nothing: "No" answers it as well. */
internal object AcceptedAnswer {
    /**
     * Whether an answer to what was asked back in [context] writes what [names] looks for, or says yes to a question
     * that does. When its options write it, only the one taken counts.
     */
    suspend fun isOf(context: ToolContext, names: (String) -> Boolean): Boolean = context.task.after
        .filterIsInstance<TaskPart.Answered>()
        .any { asked ->
            val isPut = names(asked.question) && asked.options.none(names)
            names(asked.answer) || (isPut && isYes(asked, context))
        }

    // Read by the model, in any language, and only of words of the answer: one not read is no yes.
    private suspend fun isYes(asked: TaskPart.Answered, context: ToolContext): Boolean {
        val yes = context.wordsFor(WordsQuestions.ACCEPTED, "${asked.question}\n${asked.answer}")
        return !yes.isNullOrEmpty() && TextFolder.fold(yes) in TextFolder.fold(asked.answer)
    }
}
