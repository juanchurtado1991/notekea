package app.notekea.core.memory.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** What of the memory a turn is given, with no model call. */
class MemoryLinesTest {
    private val short = line(MemorySection.ANSWERS, "In Spanish, short")
    private val home = line(MemorySection.ABOUT, "I live in Bogotá, Colombia")

    private fun line(section: MemorySection, text: String) = MemoryLine(section, text, null)

    // "add 40 to my garden budget" was not given the line of "the garden budget": a word was missing.
    @Test
    fun `every line is given, whatever its section and language`() {
        val memory = listOf(
            line(MemorySection.PEOPLE, "\"the garden budget\" is [[Garden 2026]]"),
            line(MemorySection.PLACES, "Rechnungen kommen in die `Haushalt/`"),
            line(MemorySection.AREAS, "\"work\" is the folder `Trabajo/`"),
            short,
            home,
            line(MemorySection.SOURCES, "Trusted: fao.org")
        )

        assertEquals(memory, MemoryLines.given(memory))
    }

    @Test
    fun `no more than the most characters are given, how the person likes answers and who they are kept`() {
        val long = (1..60).map { line(MemorySection.PLACES, "Notes of the kind number $it go in `Folder $it/`") }
        val given = MemoryLines.given(long + short + home)

        assertEquals(
            listOf(true, long.take(given.size - 2) + short + home),
            listOf(given.sumOf { it.text.length + 1 } <= MemoryLines.MOST_CHARS, given)
        )
    }

    @Test
    fun `a name is said when each of its words is, in any order`() {
        assertEquals(
            listOf(true, true, false),
            listOf("Call JP tomorrow" to "jp", "the team of the pool" to "the pool team", "a team" to "the pool team")
                .map { (text, name) -> MemoryLines.says(text, name) }
        )
    }
}
