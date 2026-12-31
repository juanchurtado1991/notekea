package app.notekea.feature.chat.domain.turn

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.frame.FrameEntry
import app.notekea.feature.chat.domain.language.SpokenLanguage

data class TurnTask(
    val said: String,
    val file: String? = null,
    val kept: String? = null,
    val pages: List<String> = emptyList(),
    val after: List<TaskPart> = emptyList(),
    val choice: TaskChoice? = null,
    val how: String = "",
    val language: String? = null
) {
    val text: String get() = openedWith(KEPT) + after.joinToString("") { it.text }

    val given: String?
        get() = copy(said = withoutHow())
            .openedWith("\n")
            .trim()
            .substringAfter('\n', "")
            .trim()
            .ifEmpty { TaskPart.listed(newest.pages).trim() }
            .ifEmpty { null }

    val spoken: String? get() = language ?: SpokenLanguage.of(words)

    val words: String
        get() {
            val first = said.trim().substringBefore("\n\n")

            return after.withIndex().joinToString("", first) { (index, part) ->
                when (part) {
                    is TaskPart.Answered -> "\n${part.answer}"
                    is TaskPart.GoesOn -> if (index > answeredAt) part.words else "\n${part.message}"
                }
            }
        }

    val own: String
        get() = typedAfter(openedWith(KEPT)) +
            after.filterIsInstance<TaskPart.GoesOn>().joinToString("") { TaskPart.listed(it.pages) }

    val request: String get() = typedAfter(said)

    val choices: List<TaskPart.Answered>
        get() = after.filterIsInstance<TaskPart.Answered>().filter { it.chosen != null }.asReversed()

    fun choiceIn(note: RelativePath): FrameEntry? = choices
        .mapNotNull { it.chosen }
        .firstOrNull { it.note == note && it.item == null }
        ?.entry

    val messages: List<TurnTask>
        get() = after.fold(listOf(copy(after = emptyList()))) { all, part ->
            when (part) {
                is TaskPart.GoesOn -> all + TurnTask(part.message, pages = part.pages)
                is TaskPart.Answered -> all.dropLast(1) + all.last().with(part)
            }
        }

    val newest: TurnTask get() = messages.last()

    val withoutAnswers: TurnTask get() = newest.copy(after = emptyList())

    val earlier: TurnTask?
        get() = after
            .indexOfLast { it is TaskPart.GoesOn }
            .takeIf { it >= 0 }
            ?.let { copy(after = after.take(it)) }

    val typedReply: TaskPart.Answered?
        get() = (after.lastOrNull() as? TaskPart.Answered)
            ?.takeIf { it.isTyped }

    val typedReplies: List<String> get() = typed.map { it.answer }

    private val typed: List<TaskPart.Answered>
        get() = after.filterIsInstance<TaskPart.Answered>().filter { it.isTyped }

    val answers: String get() = after.drop(answeredAt).joinToString("") { it.text }

    fun goingOn(message: String): TurnTask = with(TaskPart.GoesOn(message))

    fun answered(
        question: String,
        answer: String,
        options: List<String> = emptyList(),
        chosen: Chosen? = null,
        offered: List<Chosen> = emptyList()
    ): TurnTask = with(TaskPart.Answered(question, answer, options, chosen, offered))

    fun answersOn(things: Collection<Chosen>): List<TaskPart.Answered> = newest.after
        .filterIsInstance<TaskPart.Answered>()
        .filter { part -> part.offered.any { it in things } }

    val notesTypedOn: Set<RelativePath>
        get() = newest.typed
            .flatMap { it.offered }
            .map { it.note }
            .toSet()

    fun isAnswered(things: Collection<Chosen>): Boolean = answersOn(things).any { it.isTyped }

    fun wasAsked(options: List<String>): Boolean = newest.after.any { part ->
        part is TaskPart.Answered && part.options.toSet() == options.toSet()
    }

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

    fun searched(): TurnTask = copy(said = "$SEARCH$said", file = null, kept = null, choice = TaskChoice.Web)

    fun reading(addresses: List<String>): TurnTask {
        val last = after.indexOfLast { it is TaskPart.GoesOn }
        if (last < 0) return copy(pages = addresses)
        val ticked = TaskPart.GoesOn(newest.said, addresses)
        return copy(after = after.take(last) + ticked + after.drop(last + 1))
    }

    private val answeredAt: Int
        get() = after.indexOfFirst { it is TaskPart.Answered }.takeIf { it >= 0 } ?: after.size

    fun with(part: TaskPart): TurnTask = copy(after = after + part)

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
