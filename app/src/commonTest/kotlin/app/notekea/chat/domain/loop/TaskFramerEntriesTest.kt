package app.notekea.chat.domain.loop

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.loop.frame.FrameCandidates
import app.notekea.chat.domain.loop.frame.FramePrompts
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.frame.TaskFramer
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The frame's entries of dated records (`docs/agent-frame.md`): when the task's words tell none of them apart. */
class TaskFramerEntriesTest {
    private val engine = FakeLlmEngine()

    private val framer = TaskFramer(llmEngine = engine, modelJson = GhostModelJson())

    private fun candidate(
        path: String,
        entries: List<String>,
        headings: Map<String, String> = emptyMap()
    ) = FrameCandidates.Candidate(
        path = RelativePath(value = path),
        gist = "",
        entries = entries,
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
            task = task,
            candidates = candidates,
            memory = emptyList(),
            isChange = true
        )
    }

    // "ponle huevos a los ingredientes de las arepas" asked which ingredient (practice, 2026-12-18).
    @Test
    fun `a thing added to a section named whole opens none of its entries`() = runTest {
        val lines = listOf("- 2 cups of corn flour", "- 1 teaspoon of salt")

        val arepas = candidate(
            path = "Recipes/Arepas.md",
            entries = lines,
            headings = lines.associateWith { "Ingredients" }
        )

        val frame = frameOf(
            task = "ponle huevos a los ingredientes de las arepas",
            candidates = listOf(arepas),
            replies = mapOf(
                FramePrompts.COUNT to
                    """{"count":"one","words":"los ingredientes de las arepas","which":"","thing":"item"}""",
                FramePrompts.PICK to """{"pick":"N1"}""",
                FramePrompts.MARK_ENTRIES to """{"E1":"no","E2":"no"}"""
            )
        )

        assertEquals(
            expected = listOf(arepas.path, false),
            actual = listOf(frame?.meant, frame?.isOpen)
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-29: "pasa la cita al miércoles que viene" was settled on the one cita
    // the model marked, of three, though the task writes no word of it beyond the note's name.
    @Test
    fun `a dated record marked with no word of its own is open with the other dated records`() =
        runTest {
            val citas = candidate(
                path = "Personal/Citas.md",
                entries = listOf(
                    "- 2026-11-16 09:15 · Médico de cabecera",
                    "- 2026-11-20 12:00 · Gestoría",
                    "- 2026-11-24 08:30 · ITV del coche"
                )
            )

            val frame = frameOf(
                task = "pasa la cita al miércoles que viene",
                candidates = listOf(citas),
                replies = mapOf(
                    FramePrompts.COUNT to """{"count":"one","words":"la cita","which":"","thing":"item"}""",
                    FramePrompts.PICK to """{"pick":"N1"}""",
                    FramePrompts.MARK_ENTRIES to """{"E1":"yes","E2":"no","E3":"no"}"""
                )
            )

            assertEquals(expected = citas.entries, actual = frame?.openEntries)
        }

    // The 12B's blind pool, seed 10, 2026-11-29: "change the GP appointment" was open between every dated record, as
    // GP, two letters, was no word the marked one writes.
    @Test
    fun `initials the task writes tell the dated record marked apart`() = runTest {
        val appointments = candidate(
            path = "Personal/Appointments.md",
            entries = listOf("- 2026-11-16 09:15 · GP check-up", "- 2026-11-20 12:00 · Dentist")
        )

        val frame = frameOf(
            task = "change the GP appointment to 17:10",
            candidates = listOf(appointments),
            replies = mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"the GP appointment","which":"","thing":"item"}""",
                FramePrompts.PICK to """{"pick":"N1"}""",
                FramePrompts.MARK_ENTRIES to """{"E1":"yes","E2":"no"}"""
            )
        )

        assertEquals(
            expected = appointments.entries[0],
            actual = frame?.entry
        )
    }

    // The 12B's blind pool, seed 11, 2026-11-29: "move the pickup to Friday" marked none of the pickups and was
    // settled on the whole note, though it changes one of them.
    @Test
    fun `a change marking none of a note's dated records leaves them open`() = runTest {
        val pickups = candidate(
            path = "Donations/Pickups.md",
            entries = listOf(
                "- Fairmount Bakery — Wed 2026-11-12, 07:30",
                "- Ostrowski Deli — Thu 2026-11-13, 09:00"
            )
        )

        val frame = frameOf(
            task = "move the pickup to Friday",
            candidates = listOf(pickups),
            replies = mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"the pickup","which":"","thing":"item"}""",
                FramePrompts.PICK to """{"pick":"N1"}""",
                FramePrompts.MARK_ENTRIES to """{"E1":"no","E2":"no"}"""
            )
        )

        assertEquals(expected = pickups.entries, actual = frame?.openEntries)
    }

    // The 12B's blind pool, seed 11, 2026-11-29: once the unmarked records were all left open, "move my call with
    // Tom Okafor" and "the Okafor invoice from 2026-10-20" were asked, though the task names the one.
    @Test
    fun `of the dated records none was marked, those that write the task's words, then its dates, stay open`() =
        runTest {
            val calls = candidate(
                path = "Work/Calls.md",
                entries = listOf(
                    "- 2026-11-12 10:00 — Tom Okafor, invoice 2026-10-20",
                    "- 2026-11-14 09:00 — Tom Okafor, invoice 2026-10-28",
                    "- 2026-11-15 11:00 — Rita Gomes"
                )
            )

            suspend fun open(task: String): List<String>? {
                val frame = frameOf(
                    task = task,
                    candidates = listOf(calls),
                    replies = mapOf(
                        FramePrompts.COUNT to """{"count":"one","words":"the call","which":"","thing":"item"}""",
                        FramePrompts.PICK to """{"pick":"N1"}""",
                        FramePrompts.MARK_ENTRIES to """{"E1":"no","E2":"no","E3":"no"}"""
                    )
                )

                return frame?.openEntries?.ifEmpty { listOfNotNull(frame.entry) }
            }

            assertEquals(
                expected = listOf(
                    calls.entries.take(n = 2),
                    calls.entries.take(n = 1),
                    calls.entries
                ),
                actual = listOf(
                    open(task = "move my call with Tom Okafor to 16:00"),
                    open(task = "move my call about the Okafor invoice from 2026-10-20 to 16:00"),
                    open(task = "move the call to 16:00")
                )
            )
        }

    // The 12B's blind pool, seed 13, 2026-11-29: "set the status of T-1052 to waiting-supplier" opened two of its
    // tasks, though status is a property of the note.
    @Test
    fun `a property the note has, named by the task, is a change to the note, none of its entries`() =
        runTest {
            val ticket = FrameCandidates.Candidate(
                path = RelativePath(value = "Tickets/T-1052 Pieter Mol.md"),
                gist = "",
                entries = listOf("- [x] Claim sent to the supplier — 2026-11-06", "- [ ] Wait for supplier answer — 2026-11-07"),
                properties = setOf("status", "customer")
            )

            suspend fun entries(task: String) = frameOf(
                task = task,
                candidates = listOf(ticket),
                replies = mapOf(
                    FramePrompts.COUNT to """{"count":"one","words":"T-1052","which":"","thing":"item"}""",
                    FramePrompts.PICK to """{"pick":"N1"}""",
                    FramePrompts.MARK_ENTRIES to """{"E1":"no","E2":"yes"}"""
                )
            )?.entry

            assertEquals(
                expected = listOf(null, ticket.entries[1]),
                actual = listOf(
                    entries(task = "set the status of T-1052 to waiting-supplier"),
                    entries(task = "mark the supplier answer of T-1052 as done")
                )
            )
        }

    // The code review of 2026-11-30: a date key of the note made a change to the dentist line the note's.
    @Test
    fun `a property the note has is no change to it when an entry writes another word of the task`() =
        runTest {
            val calendar = FrameCandidates.Candidate(
                path = RelativePath(value = "Admin/Calendar.md"),
                gist = "",
                entries = listOf("- 2026-11-24 09:00 — dentist", "- 2026-11-27 18:00 — physio"),
                properties = setOf("date")
            )

            val frame = frameOf(
                task = "change the date of the dentist appointment to Friday",
                candidates = listOf(calendar),
                replies = mapOf(
                    FramePrompts.COUNT to """{"count":"one","words":"the dentist appointment","which":"","thing":"item"}""",
                    FramePrompts.PICK to """{"pick":"N1"}""",
                    FramePrompts.MARK_ENTRIES to """{"E1":"yes","E2":"no"}"""
                )
            )

            assertEquals(
                expected = calendar.entries[0],
                actual = frame?.entry
            )
        }

    // The code review of 2026-12-01: "untick the sworn translation" was settled on the one box not ticked, though
    // the model marked the ticked one.
    @Test
    fun `a ticked box marked alone is not overruled by the one box not ticked`() = runTest {
        val visa = candidate(
            path = "Trámites/Visado.md",
            entries = listOf(
                "- [x] Traducción jurada del pasaporte",
                "- [ ] Traducción jurada del libro de familia"
            )
        )

        val frame = frameOf(
            task = "desmarca la traducción jurada",
            candidates = listOf(visa),
            replies = mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"la traducción jurada","which":"","thing":"item"}""",
                FramePrompts.PICK to """{"pick":"N1"}""",
                FramePrompts.MARK_ENTRIES to """{"E1":"yes","E2":"no"}"""
            )
        )

        assertEquals(expected = visa.entries, actual = frame?.openEntries)
    }
}
