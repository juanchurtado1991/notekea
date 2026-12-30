package app.notekea.feature.chat.domain.guards

import app.notekea.feature.chat.domain.guards.Times.EVERY_TIME
import app.notekea.feature.chat.domain.guards.TurnRule.Ban
import app.notekea.feature.chat.domain.guards.TurnRule.Correction
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.turn.TurnState

internal object ChatRules {
    private val ANSWERS = setOf(Move.ANSWER)
    private val PROPOSES = setOf(Move.PROPOSE)
    private val CHANGES = setOf(Move.CHANGE)
    private val SEARCHES = setOf(Move.SEARCH_WEB)
    private val WORKED_OUT = ANSWERS + CHANGES + Move.LOOK

    // Must come first: a call's text is judged only once what it needs has been read.
    private val unread: List<TurnRule> = listOf(
        Correction("a conclusion from text unread", WORKED_OUT, EVERY_TIME) { call, state ->
            MustRead.concludedOf(call, state)
        }
    )

    private val proposals = listOf(
        told("a waiting change lost", PROPOSES) { _, state ->
            WaitingChanges.heldOf(state)
        }
    )

    private val web = listOf(
        banned("a person's details searched", SEARCHES) { call, state ->
            WebChecks.detailsSearched(call, state)
        },
        banned("an own note searched", SEARCHES) { call, state ->
            WebChecks.ownNoteSearched(call, state)
        }
    )

    private val meant = listOf(
        told("another note changed", CHANGES) { call, state ->
            FrameChoice.changedOf(call, state)
        },
        told("notes that fit unread", ANSWERS) { _, state ->
            MustRead.fittingOf(state)
        }
    )

    private val written = listOf(
        Correction("a figure no tool gave", ANSWERS + PROPOSES + CHANGES, EVERY_TIME) { call, state ->
            AnswerFigures.heldOf(call, state)
        },
        told("a blank left to fill", CHANGES, EVERY_TIME) { call, state ->
            UnfilledText.heldOf(call, state)
        }
    )

    fun of(members: ConditionMembers): TurnRules = TurnRules(
        unread + proposals + web + meant + written + looked(members)
    )

    private fun looked(members: ConditionMembers): List<TurnRule> = listOf(
        told("notes left out", PROPOSES) { _, state ->
            members.heldOf(state)
        }
    )

    private fun told(
        name: String,
        holds: Set<Move>,
        times: Times = Times.ONCE,
        check: suspend (ToolCall, TurnState) -> String?
    ): TurnRule = Correction(name, holds, times) { call, state -> check(call, state)?.let { Hold(it) } }

    private fun banned(
        name: String,
        holds: Set<Move>,
        check: suspend (ToolCall, TurnState) -> String?
    ): TurnRule = Ban(name, holds) { call, state -> check(call, state)?.let { Hold(it) } }
}
