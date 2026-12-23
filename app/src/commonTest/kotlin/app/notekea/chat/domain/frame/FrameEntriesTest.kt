package app.notekea.chat.domain.frame

import kotlin.test.Test
import kotlin.test.assertEquals

/** The entries a change to one line of a note could be about, told by the words the task says it by. */
class FrameEntriesTest {
    private fun fits(
        said: String,
        note: FrameCandidates.Candidate,
        days: List<String> = emptyList()
    ) = FrameEntries.meantOf(said, note, AskedDays(null, days))

    @Test
    fun `an entry that writes every word of the thing is it, several stay open, and none leaves them all open`() {
        val garden = candidate(
            "Garden/Jobs.md",
            listOf("- [ ] Prune the roses, front bed", "- [ ] Prune the olive tree", "- [ ] Water the front bed")
        )

        assertEquals(
            listOf(garden.entries.take(1), garden.entries.take(2), garden.entries.drop(1), garden.entries),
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
    fun `entries none of whose words the thing writes stay open, and one alone is never settled on`() {
        val visits = candidate("Clinic/Log.md", listOf("- 12/01 Berta", "- 12/09 Samuel"))
        val one = candidate("Clinic/Log.md", listOf("- 12/01 Berta"))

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
                fits("the december session", sessions, listOf("--12", "2026-12-12")),
                fits("the session", sessions, listOf("--01")),
                fits("the friday session", sessions, listOf("fri"))
            )
        )
    }

    @Test
    fun `more entries than can be offered are cut`() {
        val many = candidate("Shop/Orders.md", (1..30).map { "- Order $it" })

        assertEquals(listOf(12, 1), listOf(fits("the order", many).size, fits("order 27", many).size))
    }

    // A year's log opens with the sessions no one moves any more: the first twelve hid the one meant.
    @Test
    fun `of more dated entries than can be offered, the nearest to today are, in the note's order`() {
        val sessions = candidate("Tattoo/Log.md", (1..28).map { "- 2026-11-${it.toString().padStart(2, '0')} session" })

        assertEquals(
            sessions.entries.subList(16, 28),
            FrameEntries.meantOf("the session", sessions, AskedDays("2026-11-28"))
        )
    }
}
