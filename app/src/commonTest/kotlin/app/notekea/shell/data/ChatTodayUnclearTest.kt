package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatAction
import app.notekea.chat.presentation.model.ChatEffect
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.chat.presentation.model.ChatState
import app.notekea.chat.presentation.viewmodel.ChatActions
import app.notekea.chat.presentation.viewmodel.ChatHost
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.presentation.ViewModelHost
import co.touchlab.kermit.Logger
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** A card that writes in today's note, in a vault where another note may be it: which one is asked, then done once. */
class ChatTodayUnclearTest {
    private val fixture = ChatRunnerFixture()
    private val store = fixture.store
    private val host = ChatHost(StateHost(), Logger)
    private val actions = ChatActions(ChatRunnerFixture.VAULT, fixture.runner, host)

    private val entry: ChatEntry
        get() = host.state.value.entries
            .single()

    private val status: ActionStatus? get() = entry.action?.status

    @Test
    fun `a doubt about today's note is asked on the card with the notes it may be, and nothing is written`() = runTest {
        holdUnclearDay()

        actions.confirm(entry)

        assertEquals(
            listOf(ActionStatus.PROPOSED, QUESTION, QUESTION, ACTIONS),
            listOf(status, entry.action?.problem, entry.action?.unclearDay, entry.action?.steps)
        )

        assertEquals(mapOf(UNCLEAR to MINE), written())
    }

    @Test
    fun `the note chosen takes the changes once, and Undo gives it back as it was`() = runTest {
        holdUnclearDay()
        actions.confirm(entry)
        val asked = entry

        actions.confirmOnDay(asked, UNCLEAR)
        val done = Triple(status, entry.action?.problem, written())
        actions.undo(entry)

        assertEquals(
            Triple(ActionStatus.DONE, null, mapOf(UNCLEAR to "$MINE\n- [ ] Call Ana\n\nSunny\n")) to
                (ActionStatus.UNDONE to mapOf(UNCLEAR to MINE)),
            done to (status to written())
        )
    }

    @Test
    fun `a new note for today is made once for all the changes, and Undo takes it away`() = runTest {
        holdUnclearDay()
        actions.confirm(entry)

        actions.confirmOnDay(entry, null)
        val done = status to written()
        actions.undo(entry)

        assertEquals(
            listOf(
                ActionStatus.DONE to mapOf(UNCLEAR to MINE, TODAY to "# Day\n\n- [ ] Call Ana\n\nSunny\n"),
                ActionStatus.UNDONE,
                listOf(TODAY)
            ),
            listOf(done, status, fixture.trash.trashed)
        )
    }

    @Test
    fun `a new note wanted before midnight is asked again when the next day is in doubt too`() = runTest {
        holdUnclearDay()
        actions.confirm(entry)
        fixture.clock.currentTime = Instant.parse("2026-11-11T00:01:00Z")

        actions.confirmOnDay(entry, null)
        val askedAgain = Triple(status, entry.action?.unclearDay, written())
        actions.confirmOnDay(entry, null)

        val question = ActionProblem.DayUnclear(NEXT_DAY, listOf(UNCLEAR))

        assertEquals(
            Triple(ActionStatus.PROPOSED, question, mapOf(UNCLEAR to MINE)) to
                (ActionStatus.DONE to setOf(UNCLEAR, RelativePath("journal/2026-11-11.md"))),
            askedAgain to (status to written().keys)
        )
    }

    private fun written(): Map<RelativePath, String> = store.texts - TEMPLATE

    private fun holdUnclearDay() {
        fixture.holding(mapOf(UNCLEAR to MINE, TEMPLATE to "# Day\n"))

        fixture.settings.dailyNotes = DailyNoteSettings.DEFAULT.copy(
            template = "Day",
            unclear = listOf(DAY, NEXT_DAY).associateWith { listOf(UNCLEAR) }
        )
    }

    private class StateHost : ViewModelHost<ChatState, ChatEffect> {
        private val proposed = ChatAction(ActionStatus.PROPOSED, steps = ACTIONS)

        override val state = MutableStateFlow(
            ChatState(listOf(ChatPreviewData.answered.copy(action = proposed)))
        )

        override fun reduce(transform: (ChatState) -> ChatState) = state.update(transform)

        override fun emit(effect: ChatEffect) = Unit

        override fun launch(onError: ((Throwable) -> Unit)?, block: suspend () -> Unit): Job = Job()
    }

    private companion object {
        const val MINE = "- [ ] Mine"
        val TEMPLATE = RelativePath("Day.md")
        val TODAY = RelativePath("journal/2026-11-10.md")
        val UNCLEAR = RelativePath("journal/2026 11 10.md")
        val DAY = CalendarDate(2026, 11, 10)
        val NEXT_DAY = CalendarDate(2026, 11, 11)
        val QUESTION = ActionProblem.DayUnclear(DAY, listOf(UNCLEAR))

        val ACTIONS = listOf(
            ActionStep(ActionKind.ADD_TASK, text = "Call Ana"),
            ActionStep(ActionKind.APPEND_TEXT, text = "Sunny")
        )
    }
}
