package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.LineEdit

/**
 * What a turn works on: the message [said] with the [file] sent, the answer [kept] or the [pages] ticked under it, what
 * was said [after] it, and the [choice] a button took. Only [text] writes it for the model.
 */
data class TurnTask(
    val said: String,
    val file: String? = null,
    val kept: String? = null,
    val pages: List<String> = emptyList(),
    val after: List<TaskPart> = emptyList(),
    val choice: TaskChoice? = null
) {
    /** The task as the model reads it. */
    val text: String get() = openedWith(KEPT) + after.joinToString("") { it.text }

    /** The text the first message gives a new note, kept as written: the lines under its first; null for none. */
    val given: String?
        get() = openedWith("\n")
            .trim()
            .substringAfter('\n', "")
            .trim()
            .ifEmpty { null }

    /** The person's own words: the first message's first paragraph, those that go on with it and their answers. */
    val words: String
        get() {
            val first = said.trim().substringBefore("\n\n")

            return after.withIndex().joinToString("", first) { (index, part) ->
                when (part) {
                    is TaskPart.Answered -> "\n${part.answer}"

                    // After an answer it is read with its lead, as the measured prompts have it.
                    is TaskPart.GoesOn -> if (index > answeredAt) part.text else "\n${part.message}"
                }
            }
        }

    /** The words said last: the message, or the answer to what was asked back of it. */
    val lastSaid: String
        get() = when (val last = after.lastOrNull()) {
            is TaskPart.GoesOn -> last.message
            is TaskPart.Answered -> last.answer
            null -> said
        }

    /** Each message apart, with the answers to what was asked back of it: the oldest first. */
    val messages: List<TurnTask>
        get() = after.fold(listOf(copy(after = emptyList()))) { all, part ->
            when (part) {
                is TaskPart.GoesOn -> all + TurnTask(part.message)
                is TaskPart.Answered -> all.dropLast(1) + all.last().with(part)
            }
        }

    val newest: TurnTask get() = messages.last()

    /** The task before its [newest] message; null when it goes on with none. */
    val earlier: TurnTask?
        get() = after
            .indexOfLast { it is TaskPart.GoesOn }
            .takeIf { it >= 0 }
            ?.let { copy(after = after.take(it)) }

    /** What the person typed in place of clicking one of the options last asked back; null when they did not. */
    val typedReply: TaskPart.Answered?
        get() = (after.lastOrNull() as? TaskPart.Answered)
            ?.takeIf { it.options.isNotEmpty() && it.answer !in it.options }

    /** The task until the chat first asked back, and what followed: its questions and the person's answers. */
    val unanswered: TurnTask get() = copy(after = after.take(answeredAt))
    val answers: String get() = after.drop(answeredAt).joinToString("") { it.text }

    fun goingOn(message: String): TurnTask = with(TaskPart.GoesOn(message))

    fun answered(question: String, answer: String, options: List<String> = emptyList()): TurnTask =
        with(TaskPart.Answered(question, answer, options))

    /** Whether the person was asked to choose between [options], in any order, and has said something to it. */
    fun wasAsked(options: List<String>): Boolean = newest.after.any { part ->
        part is TaskPart.Answered && part.options.toSet() == options.toSet()
    }

    /** The task with each line that answered it as the changes [done] since left it: it goes on being the choice. */
    fun changedBy(done: List<ActionStep>): TurnTask = copy(
        after = after.map { part ->
            if (part is TaskPart.Answered) part.copy(answer = done.fold(part.answer, ::lineAfter)) else part
        }
    )

    /** The web searched for what was asked, without the file sent or the answer kept: what is the person's stays here. */
    fun searched(): TurnTask = copy(said = "$SEARCH$said", file = null, kept = null, choice = TaskChoice.Web)

    private val answeredAt: Int
        get() = after.indexOfFirst { it is TaskPart.Answered }.takeIf { it >= 0 } ?: after.size

    private fun lineAfter(line: String, step: ActionStep): String {
        val isChanged = step.kind == ActionKind.CHANGE_LINE && step.line?.trim() == line
        return if (isChanged) LineEdit.written(line, step.text.orEmpty()).trim() else line
    }

    private fun with(part: TaskPart): TurnTask = copy(after = after + part)

    private fun openedWith(lead: String): String = listOfNotNull(
        said,
        file?.let { "\n\n$it" },
        kept?.let { "$lead$it" },
        pages.takeIf { it.isNotEmpty() }?.joinToString("\n", "\n\n")
    ).joinToString("")

    private companion object {
        const val KEPT = "\n\nThe answer to keep:\n"
        const val SEARCH = "Search the web: "
    }
}
