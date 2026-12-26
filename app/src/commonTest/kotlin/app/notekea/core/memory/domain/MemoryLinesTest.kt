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
    fun `no more than the most bytes are given, how the person likes answers and who they are kept`() {
        val long = (1..90).map { line(MemorySection.PLACES, "Notes of the kind number $it go in `Folder $it/`") }
        val given = MemoryLines.given(long + short + home)
        val size = given.sumOf { it.text.encodeToByteArray().size + 1 }

        assertEquals(
            listOf<Any>(true, long.take(given.size - 2) + short + home, long.drop(given.size - 2)),
            listOf(size <= MemoryLines.MOST_BYTES, given, MemoryLines.leftOut(long + short + home))
        )
    }

    // A character of Japanese is a token or more, one of English a quarter: counted alike, one overflowed the prompt.
    @Test
    fun `fewer characters are given of a script that takes more of the prompt for each`() {
        val given = listOf("a", "記").map { letter ->
            MemoryLines.given((10..69).map { line(MemorySection.OTHER, letter.repeat(100) + it) }).size
        }

        assertEquals(listOf(29, 9), given)
    }

    // A script without spaces was one word to the match, and a value written in it was never said.
    @Test
    fun `a word is found in a text without spaces, beside another script too, and one it does not write is not`() {
        val task = "Homeのステータスを完了にして"

        assertEquals(
            listOf(true, true, true, false, false),
            listOf("完了", "Home", "home ステータス", "進行中", "Hom").map { MemoryLines.says(task, it) }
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
