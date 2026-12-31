package app.notekea.feature.chat.data

import app.notekea.core.common.files.RelativePath
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.answer.AnswerSource
import app.notekea.feature.chat.domain.conversation.ProposalOutcome
import app.notekea.feature.chat.domain.conversation.ProposedChange
import app.notekea.feature.chat.domain.conversation.TurnItem
import app.notekea.feature.chat.domain.writing.ReadPage

internal object TurnItemMappers {
    private const val CALL = "call"
    private const val TEXT = "text"
    private const val PROPOSAL = "proposal"

    fun toStored(item: TurnItem): StoredTurnItem = when (item) {
        is TurnItem.Call -> {
            StoredTurnItem(
                CALL,
                item.name,
                item.target,
                item.isChange
            )
        }

        is TurnItem.Text -> {
            StoredTurnItem(
                TEXT,
                text = item.text,
                sources = item.sources.map { source ->
                    StoredAnswerSource(
                        source.number,
                        source.note.value,
                        headingPath = source.headingPath,
                        first = source.range.first,
                        last = source.range.last,
                        text = source.text
                    )
                },
                pages = item.pages.map { StoredReadPage(it.address, it.title) },
                unbacked = item.unbacked,
                webProblem = item.webProblem?.name,
                isBeside = item.isBeside,
                assumed = item.assumed,
                isCut = item.isCut,
                readInPart = item.readInPart
            )
        }

        is TurnItem.Proposal -> {
            StoredTurnItem(
                PROPOSAL,
                outcome = item.outcome.name,
                problem = item.problem,
                changes = item.changes.map { change ->
                    StoredProposedChange(
                        change.kind.name,
                        change.title,
                        change.start,
                        change.notes.map { it.value },
                        change.property,
                        change.pages,
                        change.isGiven,
                        change.made.map { it.value }
                    )
                }
            )
        }
    }

    fun toDomain(stored: StoredTurnItem): TurnItem? = when (stored.type) {
        CALL -> {
            TurnItem.Call(stored.name, stored.target, stored.isChange)
        }

        TEXT -> {
            TurnItem.Text(
                stored.text,
                stored.sources.map { sourceOf(it) },
                stored.pages.map { ReadPage(it.address, it.title) },
                stored.unbacked,
                WebSearchProblem.entries.firstOrNull { it.name == stored.webProblem },
                stored.isBeside,
                stored.assumed,
                stored.isCut,
                stored.readInPart
            )
        }

        PROPOSAL -> {
            TurnItem.Proposal(
                stored.changes.mapNotNull { changeOf(it) },
                ProposalOutcome.entries.firstOrNull {
                    it.name == stored.outcome
                } ?: ProposalOutcome.PROPOSED,
                stored.problem
            )
        }

        else -> {
            null
        }
    }

    fun sourceOf(stored: StoredAnswerSource): AnswerSource = AnswerSource(
        stored.number,
        RelativePath(stored.note),
        stored.headingPath,
        stored.first..stored.last,
        stored.text
    )

    private fun changeOf(stored: StoredProposedChange): ProposedChange? {
        val kind = ActionKind.entries.firstOrNull { it.name == stored.kind } ?: return null

        return ProposedChange(
            kind,
            stored.notes.map { RelativePath(it) },
            stored.start,
            stored.title,
            stored.property,
            stored.pages,
            stored.isGiven,
            stored.made.map { RelativePath(it) }
        )
    }
}
