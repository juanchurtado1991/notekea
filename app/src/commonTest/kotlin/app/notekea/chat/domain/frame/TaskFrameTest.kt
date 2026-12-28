package app.notekea.chat.domain.frame

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What a frame says the turn must do: one thing meant and several fitting is open, one fitting is settled, several
 * meant is never asked; only the task's own words become a memory line.
 */
class TaskFrameTest {
    private val home = RelativePath("Home/Budget.md")
    private val work = RelativePath("Work/Budget.md")
    private val dentist = RelativePath("Health/Dentist.md")

    private fun frame(count: FrameCount, vararg targets: FrameTarget) = TaskFrame(
        targets.toList(),
        count,
        listOf(home, work, dentist),
        "the budget"
    )

    @Test
    fun `one meant and two fitting is open, its options the notes' paths`() {
        val open = frame(FrameCount.ONE, FrameTarget(home), FrameTarget(work))

        assertEquals(
            listOf(true, listOf("Home/Budget", "Work/Budget"), null),
            listOf(open.isOpen, open.options, open.meant)
        )
    }

    @Test
    fun `one entry meant of three in a note is open, and one entry fitting is settled`() {
        val entries = entriesOf("- 12/01 10:00 cleaning", "- 12/09 16:30 filling", "- 01/14 09:00 check-up")

        val open = frame(
            FrameCount.ONE,
            FrameTarget(dentist, entries)
        )

        val settled = frame(
            FrameCount.ONE,
            FrameTarget(
                dentist,
                entries.take(1)
            )
        )

        assertEquals(
            listOf(true, entries.map { it.line }, false, dentist, entries.first()),
            listOf(open.isOpen, open.options, settled.isOpen, settled.meant, settled.entry)
        )
    }

    @Test
    fun `the namesakes are those of a note settled, none of a guess, of several or of an open one`() {
        val settled = frame(FrameCount.ONE, FrameTarget(home))
        val guessed = frame(FrameCount.ONE, FrameTarget(home, isGuessed = true))
        val several = frame(FrameCount.SEVERAL, FrameTarget(home), FrameTarget(dentist))
        val open = frame(FrameCount.ONE, FrameTarget(home), FrameTarget(dentist))

        assertEquals(
            listOf(setOf(work), emptySet(), emptySet(), emptySet()),
            listOf(settled, guessed, several, open).map { it.namesakes }
        )
    }

    @Test
    fun `several meant is never open, and the other notes shown are the ones not meant`() {
        val both = frame(FrameCount.SEVERAL, FrameTarget(home), FrameTarget(work))
        val one = frame(FrameCount.ONE, FrameTarget(work))

        assertEquals(
            listOf(false, true, listOf(dentist), listOf(home, dentist)),
            listOf(both.isOpen, both.isSeveral, both.others, one.others)
        )
    }

    @Test
    fun `an open question is remembered by the task's own words, never by words it does not write`() {
        val open = frame(FrameCount.ONE, FrameTarget(home), FrameTarget(work))

        assertEquals(
            listOf("the budget", null),
            listOf(
                open.rememberingOf("What is left in the budget?")?.said,
                open.rememberingOf("What is left in my money note?")?.said
            )
        )
    }

    @Test
    fun `the loop is told which note a settled frame means`() {
        assertEquals(
            "The task means Work/Budget. Work on it; never ask which note.",
            frame(FrameCount.ONE, FrameTarget(work)).described()
        )
    }

    // The open conversations of 2026-12-28: a guess told as fact was changed, and another note fitted as well.
    @Test
    fun `the loop is told a guess as a guess`() {
        assertEquals(
            "The task seems to mean Work/Budget, though nothing the person said settles it. Read it, and work on " +
                "another note if that one fits what they say better.",
            frame(FrameCount.ONE, FrameTarget(work, isGuessed = true)).described()
        )
    }

    @Test
    fun `the loop is told the open line the request names, which stays open`() {
        val rows = candidate("Lavori/Preventivi.md", listOf("- Dana Conti, inviato", "- Ugo Rossi, inviato"))
        val asked = CandidateLines.of(Wording("il preventivo", "ha detto sì Dana"), rows, listOf(rows), null)
        val open = frame(FrameCount.ONE, FrameTarget(rows.path, rows.entries, lines = asked))

        assertEquals(
            listOf(
                "The task means Lavori/Preventivi, and names of its lines \"- Dana Conti, inviato\" alone. Work on " +
                    "it; never ask which note.",
                rows.entries
            ),
            listOf(open.described(), open.openEntries)
        )
    }

    // The only task still to do was taken as the one said, by a name alike.
    @Test
    fun `the one task still to do is not settled by a name it writes only alike, in any language`() {
        fun entryOf(thing: String, request: String, open: String): FrameEntry? {
            val tasks = candidate("Home/List.md", listOf("- [x] Ana", "- [ ] $open"))
            val asked = CandidateLines.of(Wording(thing, request), tasks, listOf(tasks), null)
            return frame(FrameCount.ONE, FrameTarget(tasks.path, tasks.entries, lines = asked)).ofOpenTasks(null).entry
        }

        assertEquals(
            listOf(null, "- [ ] Luisa", null, null),
            listOf(
                entryOf("Luis", "tick Luis off", "Luisa"),
                entryOf("Luisa", "tick Luisa off", "Luisa"),
                entryOf("Paulas Aufgabe", "hak Paulas Aufgabe ab", "Paula"),
                entryOf("la visita de Luis", "marca la visita de Luis", "Visita Luisa")
            ).map { it?.line }
        )
    }

    // The code review of 2026-12-01: several meant with none of those shown picked told the loop "each of: .".
    @Test
    fun `several meant with none picked is told as several notes to find`() {
        assertEquals(
            "The task means several notes. Find each of them; never ask which.",
            frame(FrameCount.SEVERAL).described()
        )
    }
}
