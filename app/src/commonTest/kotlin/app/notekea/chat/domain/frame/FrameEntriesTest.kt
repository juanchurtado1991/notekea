package app.notekea.chat.domain.frame

import app.notekea.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals

/** The entries a change to one line of a note could be about, told by the words the task says it by. */
class FrameEntriesTest {
    private fun fits(
        said: String,
        note: FrameCandidates.Candidate,
        days: List<String> = emptyList()
    ) = FrameEntries.meantOf(said, note, days)

    @Test
    fun `an entry that writes every word of the thing is it, several stay open, and none leaves the note whole`() {
        val garden = candidate(
            "Garden/Jobs.md",
            listOf("- [ ] Prune the roses, front bed", "- [ ] Prune the olive tree", "- [ ] Water the front bed")
        )

        assertEquals(
            listOf(garden.entries.take(1), garden.entries.take(2), emptyList(), emptyList()),
            listOf(
                fits("prune the roses", garden),
                fits("the ones to prune", garden),
                fits("water the olive tree", garden),
                fits("el seto", garden)
            )
        )
    }

    @Test
    fun `an entry is said by its heading or its note's name too, which tell none of the others apart`() {
        val orders = candidate(
            "Taller/Pedidos.md",
            listOf("- Lámpara de pie", "- Mesa de roble", "- Silla de haya"),
            mapOf(
                "- Lámpara de pie" to "## Entregados",
                "- Mesa de roble" to "## Pendientes",
                "- Silla de haya" to "## Pendientes"
            )
        )

        assertEquals(
            listOf(orders.entries.drop(1), orders.entries, orders.entries.take(1)),
            listOf(
                fits("el pedido pendiente", orders),
                fits("el pedido", orders),
                fits("el pedido de la lámpara", orders)
            )
        )
    }

    @Test
    fun `codes, dates, initials and words joined by a hyphen are told whole`() {
        val log = candidate(
            "Shop/Repairs.md",
            listOf("- 2026-10-20 · R-05 · e-bike, JM", "- 2026-10-28 · R-055 · bike, KL")
        )

        assertEquals(
            listOf(log.entries.take(1), log.entries.take(1), log.entries.drop(1), log.entries.take(1)),
            listOf(
                fits("R-05", log),
                fits("the repair of 2026-10-20", log),
                fits("KL's bike", log),
                fits("the e-bike", log)
            )
        )
    }

    @Test
    fun `dated records none of whose words the thing writes stay open`() {
        val visits = candidate("Clinic/Log.md", listOf("- 2026-11-12 Berta", "- 2026-11-19 Samuel"))
        val one = candidate("Clinic/Log.md", listOf("- 2026-11-12 Berta", "- Bring the card"))

        assertEquals(
            listOf(visits.entries, emptyList()),
            listOf(fits("la cita", visits), fits("la cita", one))
        )
    }

    @Test
    fun `a month in the words for the thing tells apart, one that is the new value does not`() {
        val sessions = candidate(
            "Tattoo/Jonas sessions.md",
            listOf("- 2026-12-05 11:00, session 2", "- 2027-01-16 11:00, session 3")
        )

        assertEquals(
            listOf(sessions.entries.take(1), sessions.entries, sessions.entries),
            listOf(
                fits("the december session", sessions, listOf("dec", "2026-12-12")),
                fits("the session", sessions, listOf("jan")),
                fits("the friday session", sessions, listOf("fri"))
            )
        )
    }

    @Test
    fun `more entries than can be offered are cut`() {
        val many = candidate("Shop/Orders.md", (1..30).map { "- Order $it" })

        assertEquals(listOf(12, 1), listOf(fits("the order", many).size, fits("order 27", many).size))
    }

    @Test
    fun `the entry the person chose when asked is it`() {
        val boxes = candidate("Visa.md", listOf("- [x] Translation, passport", "- [ ] Translation, birth record"))
        val asked = TurnTask("untick the translation")

        assertEquals(
            listOf(boxes.entries[0], null),
            listOf(
                FrameEntries.chosenOf(asked.answered("Which one?", boxes.entries[0]).text, boxes),
                FrameEntries.chosenOf(asked.text, boxes)
            )
        )
    }
}
