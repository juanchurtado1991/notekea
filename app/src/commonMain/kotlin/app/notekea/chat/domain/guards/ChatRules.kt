package app.notekea.chat.domain.guards

import app.notekea.chat.domain.guards.Times.EVERY_TIME
import app.notekea.chat.domain.guards.TurnRule.Ban
import app.notekea.chat.domain.guards.TurnRule.Correction
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.turn.TurnState

/**
 * Every rule that holds a call of the chat back, in the order they are looked at. To add one: say in its check what is
 * wrong and what to do, and add a line here with the moves it holds; what it asks for must be held by no other, unless
 * only for how the call is written.
 */
internal object ChatRules {
    private val ANSWERS = setOf(Move.ANSWER)
    private val PROPOSES = setOf(Move.PROPOSE)
    private val CHANGES = setOf(Move.CHANGE)
    private val SEARCHES = setOf(Move.SEARCH_WEB)
    private val WORKED_OUT = ANSWERS + CHANGES + Move.LOOK

    // Before any other rule: what a call says is worth looking at only once what it needs is read.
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

    // AnswerFigures counts its own times: a wrong figure is told twice.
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

    // Looked at last, as it asks the model about the notes; it remembers what it looked at.
    private fun looked(members: ConditionMembers): List<TurnRule> = listOf(
        told("notes left out", PROPOSES) { _, state ->
            members.heldOf(state)
        }
    )

    // A rule whose hold is only what the model is told.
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
