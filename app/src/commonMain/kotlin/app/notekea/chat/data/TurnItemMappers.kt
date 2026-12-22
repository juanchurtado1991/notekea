package app.notekea.chat.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.conversation.ProposalOutcome
import app.notekea.chat.domain.conversation.ProposedChange
import app.notekea.chat.domain.conversation.TurnItem
import app.notekea.chat.domain.tools.ToolOrigin
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.notes.domain.RelativePath

/** A turn's [TurnItem]s to and from what the history file holds; an item of a kind not known is left out. */
internal object TurnItemMappers {
    private const val CALL = "call"
    private const val RESULT = "result"
    private const val TEXT = "text"
    private const val PROPOSAL = "proposal"

    fun toDto(item: TurnItem): TurnItemDto = when (item) {
        is TurnItem.Call -> {
            TurnItemDto(
                CALL,
                item.name,
                item.target,
                item.isChange
            )
        }

        is TurnItem.Result -> {
            TurnItemDto(RESULT, text = item.text, origin = item.origin.name)
        }

        is TurnItem.Text -> {
            TurnItemDto(
                TEXT,
                text = item.text,
                sources = item.sources.map { source ->
                    AnswerSourceDto(
                        source.number,
                        source.note.value,
                        headingPath = source.headingPath,
                        first = source.range.first,
                        last = source.range.last,
                        text = source.text
                    )
                },
                pages = item.pages.map { ReadPageDto(it.address, it.title) }
            )
        }

        is TurnItem.Proposal -> {
            TurnItemDto(
                PROPOSAL,
                outcome = item.outcome.name,
                problem = item.problem,
                changes = item.changes.map { change ->
                    ProposedChangeDto(
                        change.kind.name,
                        change.title,
                        change.start,
                        change.notes.map { it.value },
                        change.property
                    )
                }
            )
        }
    }

    fun toDomain(dto: TurnItemDto): TurnItem? = when (dto.type) {
        CALL -> {
            TurnItem.Call(dto.name, dto.target, dto.isChange)
        }

        // Text whose origin is not known is not taken for the person's notes.
        RESULT -> {
            TurnItem.Result(
                dto.text,
                ToolOrigin.entries.firstOrNull {
                    it.name == dto.origin
                } ?: ToolOrigin.UNTRUSTED
            )
        }

        TEXT -> {
            TurnItem.Text(
                dto.text,
                dto.sources.map { sourceOf(it) },
                dto.pages.map { ReadPage(it.address, it.title) }
            )
        }

        PROPOSAL -> {
            TurnItem.Proposal(
                dto.changes.mapNotNull { changeOf(it) },
                ProposalOutcome.entries.firstOrNull {
                    it.name == dto.outcome
                } ?: ProposalOutcome.PROPOSED,
                dto.problem
            )
        }

        else -> {
            null
        }
    }

    fun sourceOf(dto: AnswerSourceDto): AnswerSource = AnswerSource(
        dto.number,
        RelativePath(dto.note),
        dto.headingPath,
        dto.first..dto.last,
        dto.text
    )

    private fun changeOf(dto: ProposedChangeDto): ProposedChange? {
        val kind = ActionKind.entries.firstOrNull { it.name == dto.kind } ?: return null

        return ProposedChange(
            kind,
            dto.notes.map { RelativePath(it) },
            dto.start,
            dto.title,
            dto.property
        )
    }
}
