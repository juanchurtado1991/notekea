package app.notekea.chat.domain.turn

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.frame.FrameCandidates
import app.notekea.chat.domain.frame.FramePrompts
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.frame.TaskFramer
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The frame's entries of dated records (`docs/agent-frame.md`): when the task's words tell none of them apart. */
class TaskFramerEntriesTest {
    private val engine = FakeLlmEngine()

    private val framer = TaskFramer(engine, GhostModelJson())

    private fun candidate(
        path: String,
        entries: List<String>,
        headings: Map<String, String> = emptyMap()
    ) = FrameCandidates.Candidate(
        RelativePath(path),
        "",
        entries,
        headings = headings
    )

    // Each question's reply, by the prompt that asks it.
    private suspend fun frameOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        replies: Map<String, String>
    ): TaskFrame? {
        engine.reply = { messages -> replies[messages.first().text].orEmpty() }

        return framer.frameOf(
            task,
            candidates,
            emptyList(),
            true
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-29: "pasa la cita al miércoles que viene" was settled on the one cita
    // the model marked, of three, though the task writes no word of it beyond the note's name.
    @Test
    fun `a dated record marked with no word of its own is open with the other dated records`() = runTest {
        val citas = candidate(
            "Personal/Citas.md",
            listOf(
                "- 2026-11-16 09:15 · Médico de cabecera",
                "- 2026-11-20 12:00 · Gestoría",
                "- 2026-11-24 08:30 · ITV del coche"
            )
        )

        val frame = frameOf(
            "pasa la cita al miércoles que viene",
            listOf(citas),
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"la cita","which":"","thing":"item"}""",
                FramePrompts.PICK to """{"pick":"N1"}""",
                FramePrompts.MARK_ENTRIES to """{"E1":"yes","E2":"no","E3":"no"}"""
            )
        )

        assertEquals(citas.entries, frame?.openEntries)
    }

    // The 12B's blind pool, seed 10, 2026-11-29: "change the GP appointment" was open between every dated record, as
    // GP, two letters, was no word the marked one writes.
    @Test
    fun `initials the task writes tell the dated record marked apart`() = runTest {
        val appointments = candidate(
            "Personal/Appointments.md",
            listOf("- 2026-11-16 09:15 · GP check-up", "- 2026-11-20 12:00 · Dentist")
        )

        val frame = frameOf(
            "change the GP appointment to 17:10",
            listOf(appointments),
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"the GP appointment","which":"","thing":"item"}""",
                FramePrompts.PICK to """{"pick":"N1"}""",
                FramePrompts.MARK_ENTRIES to """{"E1":"yes","E2":"no"}"""
            )
        )

        assertEquals(
            appointments.entries[0],
            frame?.entry
        )
    }

    // The 12B's blind pool, seed 11, 2026-11-29: "move the pickup to Friday" marked none of the pickups and was
    // settled on the whole note, though it changes one of them.
    @Test
    fun `a change marking none of a note's dated records leaves them open`() = runTest {
        val pickups = candidate(
            "Donations/Pickups.md",
            listOf(
                "- Fairmount Bakery — Wed 2026-11-12, 07:30",
                "- Ostrowski Deli — Thu 2026-11-13, 09:00"
            )
        )

        val frame = frameOf(
            "move the pickup to Friday",
            listOf(pickups),
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"the pickup","which":"","thing":"item"}""",
                FramePrompts.PICK to """{"pick":"N1"}""",
                FramePrompts.MARK_ENTRIES to """{"E1":"no","E2":"no"}"""
            )
        )

        assertEquals(pickups.entries, frame?.openEntries)
    }

    // The 12B's blind pool, seed 11, 2026-11-29: once the unmarked records were all left open, "move my call with
    // Tom Okafor" and "the Okafor invoice from 2026-10-20" were asked, though the task names the one.
    @Test
    fun `of the dated records none was marked, those that write the task's words, then its dates, stay open`() =
        runTest {
            val calls = candidate(
                "Work/Calls.md",
                listOf(
                    "- 2026-11-12 10:00 — Tom Okafor, invoice 2026-10-20",
                    "- 2026-11-14 09:00 — Tom Okafor, invoice 2026-10-28",
                    "- 2026-11-15 11:00 — Rita Gomes"
                )
            )

            suspend fun open(task: String): List<String>? {
                val frame = frameOf(
                    task,
                    listOf(calls),
                    mapOf(
                        FramePrompts.COUNT to """{"count":"one","words":"the call","which":"","thing":"item"}""",
                        FramePrompts.PICK to """{"pick":"N1"}""",
                        FramePrompts.MARK_ENTRIES to """{"E1":"no","E2":"no","E3":"no"}"""
                    )
                )

                return frame?.openEntries?.ifEmpty { listOfNotNull(frame.entry) }
            }

            assertEquals(
                listOf(
                    calls.entries.take(2),
                    calls.entries.take(1),
                    calls.entries
                ),
                listOf(
                    open("move my call with Tom Okafor to 16:00"),
                    open("move my call about the Okafor invoice from 2026-10-20 to 16:00"),
                    open("move the call to 16:00")
                )
            )
        }

    // The 12B's blind pool, seed 13, 2026-11-29: "set the status of T-1052 to waiting-supplier" opened two of its
    // tasks, though status is a property of the note.
    @Test
    fun `a property the note has, named by the task, is a change to the note, none of its entries`() = runTest {
        val ticket = FrameCandidates.Candidate(
            RelativePath("Tickets/T-1052 Pieter Mol.md"),
            "",
            listOf(
                "- [x] Claim sent to the supplier — 2026-11-06",
                "- [ ] Wait for supplier answer — 2026-11-07"
            ),
            properties = setOf("status", "customer")
        )

        suspend fun entries(task: String) = frameOf(
            task,
            listOf(ticket),
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"T-1052","which":"","thing":"item"}""",
                FramePrompts.PICK to """{"pick":"N1"}""",
                FramePrompts.MARK_ENTRIES to """{"E1":"no","E2":"yes"}"""
            )
        )?.entry

        assertEquals(
            listOf(null, ticket.entries[1]),
            listOf(
                entries("set the status of T-1052 to waiting-supplier"),
                entries("mark the supplier answer of T-1052 as done")
            )
        )
    }

    // The code review of 2026-11-30: a date key of the note made a change to the dentist line the note's.
    @Test
    fun `a property the note has is no change to it when an entry writes another word of the task`() = runTest {
        val calendar = FrameCandidates.Candidate(
            RelativePath("Admin/Calendar.md"),
            "",
            listOf("- 2026-11-24 09:00 — dentist", "- 2026-11-27 18:00 — physio"),
            properties = setOf("date")
        )

        val frame = frameOf(
            "change the date of the dentist appointment to Friday",
            listOf(calendar),
            mapOf(
                FramePrompts.COUNT to
                    """{"count":"one","words":"the dentist appointment","which":"","thing":"item"}""",
                FramePrompts.PICK to """{"pick":"N1"}""",
                FramePrompts.MARK_ENTRIES to """{"E1":"yes","E2":"no"}"""
            )
        )

        assertEquals(
            calendar.entries[0],
            frame?.entry
        )
    }

    // The code review of 2026-12-01: "untick the sworn translation" was settled on the one box not ticked, though
    // the model marked the ticked one.
    @Test
    fun `a ticked box marked alone is not overruled by the one box not ticked`() = runTest {
        val visa = candidate(
            "Trámites/Visado.md",
            listOf(
                "- [x] Traducción jurada del pasaporte",
                "- [ ] Traducción jurada del libro de familia"
            )
        )

        val frame = frameOf(
            "desmarca la traducción jurada",
            listOf(visa),
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"la traducción jurada","which":"","thing":"item"}""",
                FramePrompts.PICK to """{"pick":"N1"}""",
                FramePrompts.MARK_ENTRIES to """{"E1":"yes","E2":"no"}"""
            )
        )

        assertEquals(visa.entries, frame?.openEntries)
    }
}
