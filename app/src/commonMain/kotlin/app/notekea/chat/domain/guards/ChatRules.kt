package app.notekea.chat.domain.guards

import app.notekea.chat.domain.guards.Times.EVERY_TIME
import app.notekea.chat.domain.guards.TurnRule.Ban
import app.notekea.chat.domain.guards.TurnRule.Correction
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.turn.TurnState

/**
 * Every rule that holds a call of the chat back, in the order they are looked at. To add one: say in its check what is
 * wrong and what to do, and add a line here with the moves it holds and the one it asks for; one that holds a move
 * another asks for yields, or puts right only how the call is written.
 */
internal object ChatRules {
    private const val YIELDS = true
    private const val STANDS = false

    private val ASKS = setOf(Move.ASK)
    private val ANSWERS = setOf(Move.ANSWER)
    private val PROPOSES = setOf(Move.PROPOSE)
    private val CHANGES = setOf(Move.CHANGE)
    private val CONCLUDES = ANSWERS + PROPOSES
    private val WRITES = CONCLUDES + CHANGES
    private val SEARCHES = setOf(Move.SEARCH_WEB)
    private val CONCLUSIONS = ANSWERS + Move.LOOK

    private val questions = listOf(
        told("a choice of notes unread", ASKS, YIELDS, Move.READ_NOTE) { call, state ->
            UnreadChoice.of(call, state)
        },
        told("a place asked", ASKS, YIELDS, null) { call, state ->
            PlaceAsked.of(call, state)
        },
        Correction("a needless question", ASKS, YIELDS, null, EVERY_TIME) { _, state ->
            NeedlessEnd.askedOf(state)
        }
    )

    private val proposals = listOf(
        told("an empty proposal", PROPOSES, YIELDS, Move.CHANGE) { _, state ->
            NeedlessEnd.emptyOf(state)
        },
        told("a waiting change lost", PROPOSES, YIELDS, Move.CHANGE) { _, state ->
            WaitingChanges.heldOf(state)
        }
    )

    private val web = listOf(
        banned("a person's details searched", SEARCHES) { call, state ->
            WebChecks.detailsSearched(call, state)
        },
        banned("an own note searched", SEARCHES) { call, state ->
            WebChecks.ownNoteSearched(call, state)
        },
        told("a shop with no country", SEARCHES, STANDS, Move.ASK) { call, state ->
            WebChecks.countryUnknown(call, state)
        },
        told("a page written from notes", CHANGES, STANDS, null) { call, state ->
            WebChecks.pageWritten(call, state)
        },
        told("a page unread", Move.ENDS, YIELDS, Move.READ_PAGE) { _, state ->
            WebChecks.pagesUnread(state)
        },
        told("a web never searched", Move.ENDS, YIELDS, Move.SEARCH_WEB) { _, state ->
            WebChecks.neverSearched(state)
        },
        // After the web's: what a note is written from is looked up first.
        told("a change only answered", ANSWERS, YIELDS, Move.CHANGE) { _, state ->
            NeedlessEnd.answeredOf(state)
        }
    )

    private val meant = listOf(
        told("another note changed", CHANGES, STANDS, null) { call, state ->
            FrameChoice.changedOf(call, state)
        },
        Correction("the meant note unread", ANSWERS, YIELDS, Move.READ_NOTE) { _, state ->
            MustRead.meantOf(state)
        },
        told("a namesake in the answer", ANSWERS, STANDS, null) { _, state ->
            FrameChoice.mixedOf(state)
        },
        Correction("several notes, some unread", ANSWERS, YIELDS, Move.READ_NOTE) { _, state ->
            MustRead.severalOf(state)
        },
        Correction("must ask", Move.ENDS - Move.ASK, YIELDS, Move.ASK) { _, state ->
            UnsettledEnd.heldOf(state)
        },
        Correction("notes of the topic unread", ANSWERS, YIELDS, Move.READ_NOTE) { _, state ->
            MustRead.topicOf(state)
        }
    )

    // AnswerFigures counts its own times: a wrong figure is told twice where a tool gave the right one.
    private val written = listOf(
        Correction("a figure no tool gave", WRITES, STANDS, null, EVERY_TIME) { call, state ->
            AnswerFigures.heldOf(call, state)
        },
        told("a blank left to fill", CHANGES, STANDS, null, EVERY_TIME) { call, state ->
            UnfilledText.heldOf(call, state)
        }
    )

    fun of(
        otherTargets: OtherTargets,
        members: ConditionMembers,
        isAnswered: suspend (state: TurnState, summary: String) -> Boolean
    ): TurnRules = TurnRules(
        unread(isAnswered) + questions + proposals + web + meant + written + looked(otherTargets, members)
    )

    // Before any other rule: what a conclusion says is worth looking at only once what it needs is read.
    private fun unread(
        isAnswered: suspend (state: TurnState, summary: String) -> Boolean
    ): List<TurnRule> = listOf(
        Correction("a conclusion from text unread", CONCLUSIONS, STANDS, null, EVERY_TIME) { call, state ->
            MustRead.concludedOf(call, state)
        },
        Correction("a page unread and nothing answered", ANSWERS, STANDS, null, EVERY_TIME) { call, state ->
            MustRead.pageOf(call, state, isAnswered)
        }
    )

    // Looked at last, as each asks the model about the notes; both remember what they looked at.
    private fun looked(
        otherTargets: OtherTargets,
        members: ConditionMembers
    ): List<TurnRule> = listOf(
        Correction("a change of several", PROPOSES, YIELDS, Move.ASK, EVERY_TIME) { call, state ->
            otherTargets.heldOf(call, state)
        },
        told("notes left out", CONCLUDES, STANDS, null, EVERY_TIME) { call, state ->
            members.heldOf(call, state)
        }
    )

    // A rule whose hold is only what the model is told.
    private fun told(
        name: String,
        holds: Set<Move>,
        yields: Boolean,
        asks: Move?,
        times: Times = Times.ONCE,
        check: suspend (ToolCall, TurnState) -> String?
    ): TurnRule = Correction(name, holds, yields, asks, times) { call, state -> check(call, state)?.let { Hold(it) } }

    private fun banned(
        name: String,
        holds: Set<Move>,
        check: suspend (ToolCall, TurnState) -> String?
    ): TurnRule = Ban(name, holds) { call, state -> check(call, state)?.let { Hold(it) } }
}
