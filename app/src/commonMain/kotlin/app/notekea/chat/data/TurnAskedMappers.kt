package app.notekea.chat.data

import app.notekea.chat.domain.conversation.TurnAsked
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TaskPart
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.RelativePath

/** A [TurnAsked] to and from what the history file holds. */
internal object TurnAskedMappers {
    fun toDto(asked: TurnAsked): TurnAskedDto = TurnAskedDto(
        asked.task.said,
        asked.task.kept,
        asked.task.pages,
        asked.task.after.map { part ->
            when (part) {
                is TaskPart.GoesOn -> TaskPartDto(part.message, pages = part.pages)

                is TaskPart.Answered -> TaskPartDto(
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
        asked.remembered
    )

    fun toDomain(dto: TurnAskedDto): TurnAsked = TurnAsked(
        TurnTask(
            dto.said,
            kept = dto.kept,
            pages = dto.pages,
            after = dto.after.map { part ->
                part.message?.let { TaskPart.GoesOn(it, part.pages) } ?: TaskPart.Answered(
                    part.question,
                    part.answer,
                    part.options,
                    part.chosen?.let { chosenOf(it) },
                    part.offered.map { chosenOf(it) }
                )
            }
        ),
        dto.options,
        dto.choices.associate { it.option to chosenOf(it) },
        dto.remembered
    )

    private fun chosenOf(option: String, chosen: Chosen): ChosenDto = ChosenDto(
        option,
        chosen.note.value,
        chosen.entry?.line,
        chosen.entry?.section.orEmpty(),
        chosen.item
    )

    private fun chosenOf(dto: ChosenDto): Chosen =
        Chosen(RelativePath(dto.note), dto.line?.let { FrameEntry(it, dto.section) }, dto.item)
}
