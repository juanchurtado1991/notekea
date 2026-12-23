package app.notekea.core.memory.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** What of the memory a turn is given, with no model call. */
class MemoryLinesTest {
    private val laura = line(MemorySection.PEOPLE, "\"Laura\" is [[Laura Castro]]")
    private val recipes = line(MemorySection.PLACES, "Recipes go in `Cocina/`")
    private val work = line(MemorySection.AREAS, "\"work\" is the folder `Trabajo/`")
    private val short = line(MemorySection.ANSWERS, "In Spanish, short")
    private val home = line(MemorySection.ABOUT, "I live in Bogotá, Colombia")
    private val trusted = line(MemorySection.SOURCES, "Trusted: fao.org")
    private val all = listOf(laura, recipes, work, short, home, trusted)

    private fun line(
        section: MemorySection,
        text: String
    ) = MemoryLine(section, text, null)

    private fun relevant(
        task: String,
        isWeb: Boolean = false
    ) = MemoryLines.relevantTo(all, task, isWeb)

    @Test
    fun `how the person likes answers and who they are are always read, the sources only in web work`() {
        assertEquals(
            listOf(
                listOf(short, home),
                listOf(short, home, trusted)
            ),
            listOf(
                relevant("what time is it in Tokyo?"),
                relevant("look up tomato greenhouses", true)
            )
        )
    }

    @Test
    fun `the other lines are read when a word of the task matches them, a plural as its singular`() {
        assertEquals(
            listOf(
                listOf(laura, short, home),
                listOf(recipes, short, home),
                listOf(work, short, home),
                listOf(laura, short, home)
            ),
            listOf(
                relevant("what is Laura's phone?"),
                relevant("write a recipe for arepas"),
                relevant("search my work notes for the budget"),
                relevant("¿cuál es el correo de laura?")
            )
        )
    }

    // Bug hunt S10: a two-letter name never brought its line in, and a word of the linked note did.
    @Test
    fun `a short name brings its line in, and the linked note's words do not`() {
        val jp = line(MemorySection.PEOPLE, "\"JP\" is [[Juan Pablo Ortiz]]")

        assertEquals(
            listOf(listOf(jp), emptyList()),
            listOf("call JP tomorrow", "call Ortiz and Castro").map {
                MemoryLines.matched(
                    MemoryLines.relevantTo(
                        listOf(jp, laura),
                        it,
                        false
                    )
                )
            }
        )
    }

    @Test
    fun `no more than the most characters are read, and the steps show only the lines the task matched`() {
        val long = (1..40).map {
            line(MemorySection.ANSWERS, "Preference number $it, written out at length")
        }

        val read = MemoryLines.relevantTo(
            long + laura,
            "call Laura",
            false
        )

        assertEquals(
            listOf(true, emptyList<MemoryLine>()),
            listOf(
                read.sumOf {
                    it.text.length + 1
                } <= MemoryLines.MOST_CHARS,
                MemoryLines.matched(listOf(short, home, trusted))
            )
        )
    }

    // A list of Spanish and English words told what a line names: in German, "die" brought every line in.
    @Test
    fun `a line is read for what it names, never for the words the memory's lines share, in any language`() {
        val bills = line(MemorySection.PLACES, "Rechnungen kommen in die `Haushalt/`")

        val german = listOf(
            bills,
            line(MemorySection.PLACES, "Rezepte kommen in die `Küche/`"),
            line(MemorySection.PLACES, "Fotos kommen in die `Reisen/`"),
            line(MemorySection.AREAS, "\"Arbeit\" ist die Mappe `Büro/`")
        )

        assertEquals(
            listOf(bills),
            MemoryLines.relevantTo(german, "schreib die Rechnungen auf", false)
        )
    }

    // With one or two lines no word is shared: "the" of a task gave it the memory's only line.
    @Test
    fun `a memory of one line is read for what it names, not for its small words, in any language`() {
        val bills = line(MemorySection.PLACES, "Rechnungen für das Haus kommen in die `Haushalt/`")
        val photos = line(MemorySection.PLACES, "The photos of the trip to Rom go in `Reisen/`")

        assertEquals(
            listOf(emptyList(), listOf(bills), emptyList(), listOf(photos), listOf(photos)),
            listOf(
                bills to "wie ist die Nummer für das Hotel?",
                bills to "schreib die Rechnungen auf",
                photos to "what is the time?",
                photos to "where are my photos?",
                photos to "Bilder aus Rom suchen"
            ).map { (line, task) -> MemoryLines.relevantTo(listOf(line), task, false) }
        )
    }

    @Test
    fun `a name of several words is matched whole, a word of it alone being anyone's`() {
        val pool = line(MemorySection.PEOPLE, "\"the pool team\" is [[Swimmers]]")

        assertEquals(
            listOf(listOf(pool), emptyList()),
            listOf("write to the pool team", "what is the time?").map {
                MemoryLines.relevantTo(listOf(pool), it, false)
            }
        )
    }
}
