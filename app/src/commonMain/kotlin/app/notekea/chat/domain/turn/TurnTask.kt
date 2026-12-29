package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * What a turn works on: the message [said] with the [file] sent, the answer [kept] or the [pages] ticked under it, what
 * was said [after] it, and the [choice] a button took; [how], the words under its first line that say how to write a
 * note and are no text of it. Only [text] writes it for the model.
 */
data class TurnTask(
    val said: String,
    val file: String? = null,
    val kept: String? = null,
    val pages: List<String> = emptyList(),
    val after: List<TaskPart> = emptyList(),
    val choice: TaskChoice? = null,
    val how: String = ""
) {
    /** The task as the model reads it. */
    val text: String get() = openedWith(KEPT) + after.joinToString("") { it.text }

    /**
     * The text the first message gives a new note, kept as written: the lines under its first but [how], else the pages
     * ticked under the newest; null for none.
     */
    val given: String?
        get() = copy(said = withoutHow())
            .openedWith("\n")
            .trim()
            .substringAfter('\n', "")
            .trim()
            .ifEmpty { TaskPart.listed(newest.pages).trim() }
            .ifEmpty { null }

    /** The person's own words: the first message's first paragraph, those that go on with it and their answers. */
    val words: String
        get() {
            val first = said.trim().substringBefore("\n\n")

            return after.withIndex().joinToString("", first) { (index, part) ->
                when (part) {
                    is TaskPart.Answered -> "\n${part.answer}"

                    // After an answer it is read with its lead, as the measured prompts have it.
                    is TaskPart.GoesOn -> if (index > answeredAt) part.words else "\n${part.message}"
                }
            }
        }

    /**
     * What the person wrote, whole, with what came with it ([file], [kept], [pages]): never what the app asked, nor an
     * option they took, which is what it stands for ([TaskPart.Answered.chosen]).
     */
    val own: String
        get() = typedAfter(openedWith(KEPT)) +
            after.filterIsInstance<TaskPart.GoesOn>().joinToString("") { TaskPart.listed(it.pages) }

    /** [own] without what came with it: what the person asks, and of what. */
    val request: String get() = typedAfter(said)

    /** What the person chose when asked back, the newest first. */
    val choices: List<TaskPart.Answered>
        get() = after.filterIsInstance<TaskPart.Answered>().filter { it.chosen != null }.asReversed()

    /** The line of [note] the person chose last; null when they chose none of it, or only for one of several items. */
    fun choiceIn(note: RelativePath): FrameEntry? = choices
        .mapNotNull { it.chosen }
        .firstOrNull { it.note == note && it.item == null }
        ?.entry

    /** Each message apart, with the answers to what was asked back of it: the oldest first. */
    val messages: List<TurnTask>
        get() = after.fold(listOf(copy(after = emptyList()))) { all, part ->
            when (part) {
                is TaskPart.GoesOn -> all + TurnTask(part.message, pages = part.pages)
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
            ?.takeIf { it.isTyped }

    /** What the person wrote in place of taking an option, which says the thing asked about as much as the request. */
    val typedReplies: List<String> get() = typed.map { it.answer }

    private val typed: List<TaskPart.Answered>
        get() = after.filterIsInstance<TaskPart.Answered>().filter { it.isTyped }

    /** What followed since the chat first asked back: its questions and the person's answers. */
    val answers: String get() = after.drop(answeredAt).joinToString("") { it.text }

    fun goingOn(message: String): TurnTask = with(TaskPart.GoesOn(message))

    fun answered(
        question: String,
        answer: String,
        options: List<String> = emptyList(),
        chosen: Chosen? = null,
        offered: List<Chosen> = emptyList()
    ): TurnTask = with(TaskPart.Answered(question, answer, options, chosen, offered))

    /** What the person answered to the newest message's questions that offered any of [things], the oldest first. */
    fun answersOn(things: Collection<Chosen>): List<TaskPart.Answered> = newest.after
        .filterIsInstance<TaskPart.Answered>()
        .filter { part -> part.offered.any { it in things } }

    /** The notes the newest message's questions offered them, by a line of theirs too, when they typed instead. */
    val notesTypedOn: Set<RelativePath>
        get() = newest.typed
            .flatMap { it.offered }
            .map { it.note }
            .toSet()

    /** Whether any of [things] was offered to them and they wrote words of their own: it is not asked about again. */
    fun isAnswered(things: Collection<Chosen>): Boolean = answersOn(things).any { it.isTyped }

    /** Whether the person was asked to choose between [options], in any order, and has said something to it. */
    fun wasAsked(options: List<String>): Boolean = newest.after.any { part ->
        part is TaskPart.Answered && part.options.toSet() == options.toSet()
    }

    /** The task with what the person chose as the changes [done] since left it: it goes on being the choice. */
    fun changedBy(done: List<ActionStep>): TurnTask = copy(
        after = after.map { part ->
            when (part) {
                is TaskPart.GoesOn -> part

                is TaskPart.Answered -> part.copy(
                    chosen = part.chosen?.after(done),
                    offered = part.offered.map { it.after(done) }
                )
            }
        }
    )

    /** The web searched for what was asked, without the file sent or the answer kept: what is the person's stays here. */
    fun searched(): TurnTask = copy(said = "$SEARCH$said", file = null, kept = null, choice = TaskChoice.Web)

    /** The request with the [addresses] of the sources ticked under its answer, which are its newest message's. */
    fun reading(addresses: List<String>): TurnTask {
        val last = after.indexOfLast { it is TaskPart.GoesOn }
        if (last < 0) return copy(pages = addresses)
        val ticked = TaskPart.GoesOn(newest.said, addresses)
        return copy(after = after.take(last) + ticked + after.drop(last + 1))
    }

    private val answeredAt: Int
        get() = after.indexOfFirst { it is TaskPart.Answered }.takeIf { it >= 0 } ?: after.size

    fun with(part: TaskPart): TurnTask = copy(after = after + part)

    // [said] without the lines under its first that are, whole, one of [how]: a word one shares with them is text.
    private fun withoutHow(): String {
        val lines = said.trim().lines()
        val told = how.lines().map { it.trim() }.filter { it.isNotEmpty() }
        return (lines.take(1) + lines.drop(1).filterNot { it.trim() in told }).joinToString("\n")
    }

    private fun typedAfter(opening: String): String = after
        .mapNotNull { part ->
            when (part) {
                is TaskPart.GoesOn -> part.message
                is TaskPart.Answered -> part.answer.takeIf { part.chosen == null }
            }
        }.fold(opening) { all, said -> "$all\n$said" }

    private fun openedWith(lead: String): String = listOfNotNull(
        said,
        file?.let { "\n\n$it" },
        kept?.let { "$lead$it" },
        TaskPart.listed(pages)
    ).joinToString("")

    private companion object {
        const val KEPT = "\n\nThe answer to keep:\n"
        const val SEARCH = "Search the web: "
    }
}
