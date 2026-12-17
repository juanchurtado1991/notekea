package app.notekea.chat.domain.loop.rules

import app.notekea.chat.domain.loop.checks.AnswerFigures
import app.notekea.chat.domain.loop.checks.ConditionMembers
import app.notekea.chat.domain.loop.checks.FrameChoice
import app.notekea.chat.domain.loop.checks.NeedlessEnd
import app.notekea.chat.domain.loop.checks.OtherTargets
import app.notekea.chat.domain.loop.checks.PlaceAsked
import app.notekea.chat.domain.loop.checks.SeveralUnread
import app.notekea.chat.domain.loop.checks.TopicUnread
import app.notekea.chat.domain.loop.checks.UnfilledText
import app.notekea.chat.domain.loop.checks.UnreadChoice
import app.notekea.chat.domain.loop.checks.UnsettledEnd
import app.notekea.chat.domain.loop.checks.WaitingChanges
import app.notekea.chat.domain.loop.rules.Against.COMES_FIRST
import app.notekea.chat.domain.loop.rules.Against.CORRECTS
import app.notekea.chat.domain.loop.rules.Against.YIELDS
import app.notekea.chat.domain.loop.rules.Times.EVERY_TIME
import app.notekea.chat.domain.loop.rules.TurnRule.Ban
import app.notekea.chat.domain.loop.rules.TurnRule.Correction
import app.notekea.chat.domain.loop.web.WebChecks

/**
 * Every rule that holds a call of the chat back, in the order they are looked at. To add one: say in its check what
 * is wrong and what to do, and add a line here with the moves it holds and the one it asks for. The build fails when
 * it works against another ([RuleClash]).
 */
internal object ChatRules {
    private const val ASKED_BACK = "a question asked back"
    private const val ASKED_OF_PAGES = "a question once the pages are read"

    /** Once one of these is told, ask_user is no longer offered, unless a rule asks for it. */
    val NO_ASKING = setOf(ASKED_BACK, ASKED_OF_PAGES)

    private val ASKS = setOf(Move.ASK)
    private val ANSWERS = setOf(Move.ANSWER)
    private val PROPOSES = setOf(Move.PROPOSE)
    private val CHANGES = setOf(Move.CHANGE)
    private val CONCLUDES = ANSWERS + PROPOSES
    private val WRITES = CONCLUDES + CHANGES
    private val SEARCHES = setOf(Move.SEARCH_WEB)

    private val questions = listOf(
        Correction("a choice of notes unread", ASKS, YIELDS, Move.READ_NOTE) { call, state ->
            UnreadChoice.of(call, state)
        },
        Correction("a place asked", ASKS, YIELDS, null) { call, state ->
            PlaceAsked.of(call, state)
        },
        Correction(ASKED_BACK, ASKS, YIELDS, null, EVERY_TIME) { _, state ->
            NeedlessEnd.askedBackOf(state)
        },
        Correction("a needless question", ASKS, YIELDS, null) { _, state ->
            NeedlessEnd.askedOf(state)
        }
    )

    private val proposals = listOf(
        Correction("a change only answered", ANSWERS, YIELDS, Move.CHANGE) { _, state ->
            NeedlessEnd.answeredOf(state)
        },
        Correction("an empty proposal", PROPOSES, YIELDS, Move.CHANGE) { _, state ->
            NeedlessEnd.emptyOf(state)
        },
        Correction("a waiting change lost", PROPOSES, YIELDS, Move.CHANGE) { _, state ->
            WaitingChanges.heldOf(state)
        }
    )

    private val web = listOf(
        Ban("a person's details searched", SEARCHES) { call, state ->
            WebChecks.detailsSearched(call, state)
        },
        Ban("an own note searched", SEARCHES) { call, state ->
            WebChecks.ownNoteSearched(call, state)
        },
        Correction("a shop with no country", SEARCHES, COMES_FIRST, Move.ASK) { call, state ->
            WebChecks.countryUnknown(call, state)
        },
        Correction("a page written from notes", CHANGES, CORRECTS, null) { call, state ->
            WebChecks.pageWritten(call, state)
        },
        Correction("a page unread", Move.ENDS, YIELDS, Move.READ_PAGE) { _, state ->
            WebChecks.pagesUnread(state)
        },
        Correction("a web never searched", Move.ENDS, YIELDS, Move.SEARCH_WEB) { _, state ->
            WebChecks.neverSearched(state)
        },
        Correction("a note only answered", ANSWERS, YIELDS, Move.CHANGE) { _, state ->
            WebChecks.notWritten(state)
        },
        Correction(ASKED_OF_PAGES, ASKS, YIELDS, null, EVERY_TIME) { _, state ->
            WebChecks.askedOfPages(state)
        }
    )

    private val meant = listOf(
        Correction("another note changed", CHANGES, CORRECTS, null) { call, state ->
            FrameChoice.changedOf(call, state)
        },
        Correction("the meant note unread", ANSWERS, YIELDS, Move.READ_NOTE) { _, state ->
            FrameChoice.unreadOf(state)
        },
        Correction("a namesake in the answer", ANSWERS, CORRECTS, null) { _, state ->
            FrameChoice.mixedOf(state)
        },
        Correction("several notes, some unread", ANSWERS, YIELDS, Move.READ_NOTE) { _, state ->
            SeveralUnread.heldOf(state)
        },
        Correction(UnsettledEnd.MUST_ASK, Move.ENDS - Move.ASK, YIELDS, Move.ASK) { _, state ->
            UnsettledEnd.heldOf(state)
        },
        Correction("notes of the topic unread", ANSWERS, YIELDS, Move.READ_NOTE) { _, state ->
            TopicUnread.heldOf(state)
        }
    )

    // AnswerFigures counts its own times: a wrong figure is told twice where a tool gave the right one.
    private val written = listOf(
        Correction("a figure no tool gave", WRITES, CORRECTS, null, EVERY_TIME) { call, state ->
            AnswerFigures.heldOf(call, state)
        },
        Correction("a blank left to fill", CHANGES, CORRECTS, null, EVERY_TIME) { call, state ->
            UnfilledText.heldOf(call, state)
        }
    )

    fun of(otherTargets: OtherTargets, members: ConditionMembers): TurnRules = TurnRules(
        rules = questions + proposals + web + meant + written + looked(otherTargets, members)
    )

    // Looked at last, as each asks the model about the notes; both remember what they looked at.
    private fun looked(
        otherTargets: OtherTargets,
        members: ConditionMembers
    ): List<TurnRule> = listOf(
        Correction("a change of several", PROPOSES, YIELDS, Move.ASK, EVERY_TIME) { call, state ->
            otherTargets.heldOf(call, state)
        },
        Correction("notes left out", CONCLUDES, CORRECTS, null, EVERY_TIME) { call, state ->
            members.heldOf(call, state)
        }
    )
}
