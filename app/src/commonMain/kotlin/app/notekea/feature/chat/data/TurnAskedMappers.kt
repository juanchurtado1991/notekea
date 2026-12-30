package app.notekea.feature.chat.data

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.conversation.TurnAsked
import app.notekea.feature.chat.domain.frame.FrameEntry
import app.notekea.feature.chat.domain.turn.Chosen
import app.notekea.feature.chat.domain.turn.TaskPart
import app.notekea.feature.chat.domain.turn.TurnTask

internal object TurnAskedMappers {
    fun toStored(asked: TurnAsked): StoredTurnAsked = StoredTurnAsked(
        asked.task.said,
        asked.task.kept,
        asked.task.pages,
        asked.task.after.map { part ->
            when (part) {
                is TaskPart.GoesOn -> StoredTaskPart(part.message, pages = part.pages, pasted = part.pasted)

                is TaskPart.Answered -> StoredTaskPart(
                    null,
                    part.question,
                    part.answer,
                    part.options,
                    part.chosen?.let { chosenOf(part.answer, it) },
                    offered = part.offered.map { chosenOf("", it) }
                )
            }
        },
        asked.options,
        asked.choices.map { (option, chosen) -> chosenOf(option, chosen) },
        asked.remembered,
        asked.task.pasted
    )

    fun toDomain(stored: StoredTurnAsked): TurnAsked = TurnAsked(
        TurnTask(
            stored.said,
            kept = stored.kept,
            pages = stored.pages,
            after = stored.after.map { part ->
                part.message?.let { TaskPart.GoesOn(it, part.pages, part.pasted) } ?: TaskPart.Answered(
                    part.question,
                    part.answer,
                    part.options,
                    part.chosen?.let { chosenOf(it) },
                    part.offered.map { chosenOf(it) }
                )
            },
            pasted = stored.pasted
        ),
        stored.options,
        stored.choices.associate { it.option to chosenOf(it) },
        stored.remembered
    )

    private fun chosenOf(option: String, chosen: Chosen): StoredChosen = StoredChosen(
        option,
        chosen.note.value,
        chosen.entry?.line,
        chosen.entry?.section.orEmpty(),
        chosen.item
    )

    private fun chosenOf(stored: StoredChosen): Chosen =
        Chosen(RelativePath(stored.note), stored.line?.let { FrameEntry(it, stored.section) }, stored.item)
}
