package app.notekea.chat.domain.turn

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.frame.FrameCandidates
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.FramePrompts
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.frame.TaskFramer
import app.notekea.chat.domain.frame.candidate
import app.notekea.chat.domain.frame.framed
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The frame's entries of dated records, when the task's words tell none of them apart. */
class TaskFramerEntriesTest {
    private val engine = FakeLlmEngine()

    private val framer = TaskFramer(engine, GhostModelJson())

    // Each question's reply, by the prompt that asks it.
    private suspend fun frameOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        replies: Map<String, String>
    ): TaskFrame? = framer.framed(engine, TurnTask(task), candidates, replies)

    // The 12B's blind pool, seed 10, 2026-11-29: "pasa la cita al miércoles que viene" was settled on the one cita
    // the model marked, of three, though the task writes no word of it beyond the note's name.
    @Test
    fun `the entries of a note stay open when the thing is said by the note's name in the singular`() = runTest {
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
                FramePrompts.PICK to """{"pick":"N1"}"""
            )
        )

        assertEquals(citas.entries, frame?.openEntries)
    }

    // The 12B's blind pool, seed 10, 2026-11-29: "change the GP appointment" was open between every dated record, as
    // GP, two letters, was no word the marked one writes.
    @Test
    fun `initials the task writes tell a dated record apart`() = runTest {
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
                FramePrompts.ENTRY to """{"pick":"E1"}"""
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
    fun `a change that says its thing by the note's name alone leaves its entries open`() = runTest {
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
                FramePrompts.PICK to """{"pick":"N1"}"""
            )
        )

        assertEquals(pickups.entries, frame?.openEntries)
    }

    // The 12B's blind pool, seed 11, 2026-11-29: once the unmarked records were all left open, "move my call with
    // Tom Okafor" and "the Okafor invoice from 2026-10-20" were asked, though the task names the one.
    @Test
    fun `the dated records that write the words and the date of the thing stay open, or the one is meant`() = runTest {
        val calls = candidate(
            "Work/Calls.md",
            listOf(
                "- 2026-11-12 10:00 — Tom Okafor, invoice 2026-10-20",
                "- 2026-11-14 09:00 — Tom Okafor, invoice 2026-10-28",
                "- 2026-11-15 11:00 — Rita Gomes"
            )
        )

        suspend fun open(thing: String): List<FrameEntry>? {
            val frame = frameOf(
                "move $thing to 16:00",
                listOf(calls),
                mapOf(
                    FramePrompts.COUNT to """{"count":"one","words":"$thing","which":"","thing":"item"}""",
                    FramePrompts.PICK to """{"pick":"N1"}""",
                    FramePrompts.ENTRY to """{"pick":"E1"}"""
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
                open("my call with Tom Okafor"),
                open("my call about the Okafor invoice from 2026-10-20"),
                open("the call")
            )
        )
    }

    // The code review of 2026-12-01: "untick the sworn translation" was settled on the one box not ticked, though
    // the model marked the ticked one.
    @Test
    fun `boxes of the same words stay open, ticked or not`() = runTest {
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
                FramePrompts.PICK to """{"pick":"N1"}"""
            )
        )

        assertEquals(visa.entries, frame?.openEntries)
    }
}
