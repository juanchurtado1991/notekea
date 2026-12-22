package app.notekea.core.notes.data

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlin.test.Test
import kotlin.test.assertEquals

/** The tasks a note's lines give the cache. */
class NoteTaskCollectorTest {
    private fun tasksOf(text: String): List<NoteTask> = NoteTaskCollector()
        .apply {
            text.lines().forEach { read(it) }
        }.tasks

    @Test
    fun `a task knows where it is, its heading and whether it is done`() {
        val text = "# Plan\n\n- [ ] Write\n## Later\n- [x] Ship\n"

        val tasks = tasksOf(text)

        assertEquals(
            listOf(
                NoteTask(
                    11,
                    19,
                    "Write",
                    false,
                    "Plan"
                ),
                NoteTask(
                    32,
                    39,
                    "Ship",
                    true,
                    "Later"
                )
            ),
            tasks
        )

        assertEquals(
            'x',
            text[tasks.last().stateIndex]
        )
    }

    @Test
    fun `the Tasks plugin's date wins over a date in the text, and leaves the text`() {
        val tasks = tasksOf(
            "- [ ] Call 2026-01-01 📅 2026-11-02\n- [ ] Pay 2026-12-24\n- [ ] Nothing\n"
        )

        assertEquals(
            listOf(
                CalendarDate(2026, 11, 2),
                CalendarDate(2026, 12, 24),
                null
            ),
            tasks.map { it.date }
        )

        assertEquals(
            "Call 2026-01-01",
            tasks.first().text
        )
    }

    // Bug hunt K6: the Tasks plugin's other dates were read as due dates through the plain date.
    @Test
    fun `the Tasks plugin's created, start, scheduled, done and cancelled dates are no due date`() {
        val tasks = tasksOf(
            "- [ ] Plan ➕ 2026-01-01 🛫 2026-01-02 ⏳ 2026-01-03\n" +
                "- [x] Ship ✅ 2026-01-04\n- [ ] Drop ❌ 2026-01-05 by 2026-02-01\n"
        )

        assertEquals(
            listOf(
                null,
                null,
                CalendarDate(2026, 2, 1)
            ),
            tasks.map { it.date }
        )
    }

    @Test
    fun `a date that is no date is none, and a task reads as text`() {
        val tasks = tasksOf(
            "- [ ] Read [[Dune|the book]] **now** ^shopping\n- [ ] Later 2026-13-45\n"
        )

        assertEquals(
            listOf("Read the book now", "Later 2026-13-45"),
            tasks.map { it.text }
        )

        assertEquals(
            listOf(null, null),
            tasks.map { it.date }
        )
    }

    @Test
    fun `a date in a link, an address or code is no date of the task`() {
        val tasks = tasksOf(
            "- [ ] See [[2026-10-24 Budget]]\n- [ ] Read [post](https://a.b/2026-10-24)\n" +
                "- [ ] Run `2026-10-24`\n- [ ] Visit https://a.b/2026-10-24\n"
        )

        assertEquals(
            listOf(null, null, null, null),
            tasks.map { it.date }
        )
    }

    @Test
    fun `a task in a quote or a numbered list reads as its text`() {
        val tasks = tasksOf("> - [ ] Quoted\n1. [ ] Numbered\n")

        assertEquals(
            listOf("Quoted", "Numbered"),
            tasks.map { it.text }
        )
    }

    @Test
    fun `code is not a task, nor a heading`() {
        val tasks = tasksOf("# Real\n```\n# Fake\n- [ ] Code\n```\n- [ ] Text\n")

        assertEquals(
            listOf("Text"),
            tasks.map { it.text }
        )

        assertEquals(
            "Real",
            tasks.single().heading
        )
    }
}
