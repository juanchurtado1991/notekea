package app.notekea.chat.data

import app.notekea.chat.domain.conversation.TurnAsked
import app.notekea.chat.domain.turn.TaskPart
import app.notekea.chat.domain.turn.TurnTask

/** A [TurnAsked] to and from what the history file holds. */
internal object TurnAskedMappers {
    fun toDto(asked: TurnAsked): TurnAskedDto = TurnAskedDto(
        asked.task.said,
        asked.task.kept,
        asked.task.pages,
        asked.task.after.map { part ->
            when (part) {
                is TaskPart.GoesOn -> TaskPartDto(part.message)
                is TaskPart.Answered -> TaskPartDto(null, part.question, part.answer, part.options)
            }
        },
        asked.options
    )

    fun toDomain(dto: TurnAskedDto): TurnAsked = TurnAsked(
        TurnTask(
            dto.said,
            kept = dto.kept,
            pages = dto.pages,
            after = dto.after.map { part ->
                part.message?.let { TaskPart.GoesOn(it) }
                    ?: TaskPart.Answered(part.question, part.answer, part.options)
            }
        ),
        dto.options
    )
}
