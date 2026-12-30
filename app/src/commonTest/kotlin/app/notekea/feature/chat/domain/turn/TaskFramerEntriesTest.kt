package app.notekea.feature.chat.domain.turn

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.frame.FrameCandidates
import app.notekea.feature.chat.domain.frame.FrameEntry
import app.notekea.feature.chat.domain.frame.FramePrompts
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.frame.TaskFramer
import app.notekea.feature.chat.domain.frame.candidate
import app.notekea.feature.chat.domain.frame.framed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class TaskFramerEntriesTest {
    private val engine = FakeLlmEngine()

    private val framer = TaskFramer(engine, GhostModelJson())

    private suspend fun frameOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        replies: Map<String, String>
    ): TaskFrame? = framer.framed(engine, TurnTask(task), candidates, replies)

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
                FramePrompts.PICK to """{"pick":"N1"}"""
            )
        )

        assertEquals(appointments.entries[0], frame?.entry)
    }

    @Test
    fun `a change that says its thing by the note's name alone leaves its entries open`() = runTest {
        val pickups = candidate(
            "Donations/Pickups.md",
            listOf("- Fairmount Bakery — Wed 2026-11-12, 07:30", "- Ostrowski Deli — Thu 2026-11-13, 09:00")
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

    @Test
    fun `a dated record changed is asked about with those the words and the date fit too`() = runTest {
        val calls = candidate(
            "Work/Calls.md",
            listOf(
                "- 2026-11-12 10:00 — Tom Okafor, invoice 2026-10-20",
                "- 2026-11-14 09:00 — Tom Okafor, invoice 2026-10-28",
                "- 2026-11-15 11:00 — Rita Gomes"
            )
        )

        suspend fun asked(thing: String): List<FrameEntry>? {
            val frame = frameOf(
                "move $thing to 16:00",
                listOf(calls),
                mapOf(
                    FramePrompts.COUNT to """{"count":"one","words":"$thing","which":"","thing":"item"}""",
                    FramePrompts.PICK to """{"pick":"N1"}"""
                )
            )

            return frame?.doubting(calls.entries.first(), emptyList())?.ifEmpty { null }
        }

        assertEquals(
            listOf(
                calls.entries.take(2),
                null,
                calls.entries
            ),
            listOf(
                asked("my call with Tom Okafor"),
                asked("my call about the Okafor invoice from 2026-10-20"),
                asked("the call")
            )
        )
    }

    @Test
    fun `boxes of the same words stay open, ticked or not`() = runTest {
        val visa = candidate(
            "Trámites/Visado.md",
            listOf("- [x] Traducción jurada del pasaporte", "- [ ] Traducción jurada del libro de familia")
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
