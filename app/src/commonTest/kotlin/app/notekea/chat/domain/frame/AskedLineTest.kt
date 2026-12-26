package app.notekea.chat.domain.frame

import kotlin.test.Test
import kotlin.test.assertEquals

/** The lines of a note a request may be about, told from one another by its own words. */
class AskedLineTest {
    private fun fits(said: String, note: FrameCandidates.Candidate): List<FrameEntry> =
        FrameOffer.of(askedOf(said, note).fitting(), TODAY) { it.line }

    private fun askedOf(
        thing: String,
        note: FrameCandidates.Candidate,
        rest: String = "",
        others: List<FrameCandidates.Candidate> = emptyList()
    ) = AskedLine.of(thing, rest, note, others + note, TODAY)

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
            listOf(visits.entries, false),
            listOf(fits("la cita", visits), askedOf("la cita", one).isWhole(one.entries.single()))
        )
    }

    @Test
    fun `a month in the words for the thing tells apart, in any language the days are read in`() {
        val sessions = candidate(
            "Tattoo/Jonas sessions.md",
            listOf("- 2026-12-05 11:00, session 2", "- 2027-01-16 11:00, session 3")
        )

        assertEquals(
            listOf(sessions.entries.take(1), sessions.entries.drop(1), sessions.entries),
            listOf(
                fits("the december session", sessions),
                fits("la session de enero", sessions),
                fits("the friday session", sessions)
            )
        )
    }

    // The log writes no word of the visit but its date.
    @Test
    fun `a day in the words for the thing tells apart too, and none leaves them open`() {
        val log = candidate("Clinic/Log.md", listOf("- 2026-11-27 Berta", "- 2026-12-01 Samuel", "- 2026-12-04 Ana"))

        assertEquals(
            listOf(log.entries.take(1), log.entries.drop(2), log.entries - log.entries[1], log.entries),
            listOf(
                fits("yesterday's visit", log),
                fits("next friday's visit", log),
                fits("la visita del viernes", log),
                fits("the visit", log)
            )
        )
    }

    // Read as the day a week on, "next week" was the visit of that day alone.
    @Test
    fun `a week or a month named by itself is any of its days`() {
        val log = candidate(
            "Clinic/Log.md",
            listOf("- 2026-11-30 Berta", "- 2026-12-05 Samuel", "- 2026-12-28 Ana", "- 2027-01-04 Leo")
        )

        assertEquals(
            listOf(log.entries.take(2), log.entries.subList(1, 3)),
            listOf(fits("next week's visit", log), fits("la visita del mes que viene", log))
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
            fits("the session", sessions)
        )
    }

    // The first measurement, 2026-12-26: "the payment", in no row, asked of all, though the request names one's owner.
    @Test
    fun `a line is told by any word of the request, unless another writes them all`() {
        val fees = candidate(
            "Clases/Pagos.md",
            listOf("| Lena Ortiz | 250 | falta |", "| Marta Ruiz | 250 | falta |", "| Lena Vidal | 90 | pagado |")
        )

        fun rivals(rest: String, line: Int) = askedOf("el pago", fees, rest).rivalsOf(fees.entries[line])

        assertEquals(
            listOf(emptyList(), fees.entries.drop(2), fees.entries.drop(1), fees.entries.take(2)),
            listOf(
                rivals("Lena Ortiz ha hecho el pago", 0),
                rivals("Lena ha hecho el pago", 0),
                rivals("ha llegado el pago", 0),
                rivals("ha llegado el pago", 2)
            )
        )
    }

    // The first measurement, 2026-12-26: "la visita", in no line, was settled on the only one that writes "la".
    @Test
    fun `a short word tells a line only when it is no commoner than the thing's, in any language`() {
        val days = listOf("- the bank and the post", "- la compra de la semana", "- the garden", "- the car")
        val diary = candidate("Diary.md", days)
        val visits = candidate("Obra/Agenda.md", listOf("- 09:15 Entrega de madera", "- 10:00 Medir la escalera"))
        val sports = listOf("- Gym class 30", "- Yoga class 40", "- Call the class teacher")
        val classes = candidate("Sport/Week.md", sports)

        assertEquals(
            listOf(visits.entries, listOf(classes.entries.first()), classes.entries),
            listOf(
                askedOf("la visita", visits, others = listOf(diary)).fitting(),
                askedOf("the gym class", classes, others = listOf(diary)).fitting(),
                askedOf("the class", classes, others = listOf(diary)).fitting()
            )
        )
    }

    @Test
    fun `a plain word outside the thing tells a line only when it is no commoner than the thing`() {
        val plan = candidate("Garten/Plan.md", listOf("- Beete gießen über Nacht", "- Hecke schneiden"))
        val diary = candidate("Privat/Tagebuch.md", listOf("- ein Buch über Bäume"))
        val watered = "verschieb die Aufgabe mit den beete um einen Tag"
        val named = listOf("verschieb die Aufgabe über Ostern", watered)

        assertEquals(
            listOf(plan.entries.drop(1), emptyList()),
            named.map { askedOf("die Aufgabe", plan, it, listOf(diary)).rivalsOf(plan.entries.first()) }
        )
    }

    // The second measurement, 2026-12-26: notes of one thing share its words, and a row was asked about for it.
    @Test
    fun `a word other notes of the thing write too tells its line`() {
        val rows = listOf("| Mão de obra | 890 |", "| Azulejos | 214 |")
        val budget = candidate("Obras/Orçamento cozinha.md", rows)
        val other = candidate("Obras/Orçamento banheiro.md", listOf("| Mão de obra | 300 |"))
        val said = "passa a mão de obra da cozinha para 950"

        assertEquals(
            emptyList(),
            askedOf("o orçamento", budget, said, listOf(other)).rivalsOf(budget.entries.first())
        )
    }

    // The third measurement, 2026-12-26: of three orders that fit, the one that writes "the" was settled.
    @Test
    fun `a common short word settles none of the lines that fit, in any language`() {
        val rows = listOf("- Matten — bestellt", "- Gurte für die Halle — bestellt", "- Kissen — geliefert")
        val orders = candidate("Studio/Einkauf.md", rows)
        val studio = (1..5).map { candidate("Studio/Kurs $it.md") }
        val diary = candidate("Privat/Tagebuch.md", listOf("- die Post", "- die Bank", "- die Reise"))

        assertEquals(
            orders.entries.take(2),
            askedOf("die Ware, bestellt", orders, others = studio + diary).fitting()
        )
    }

    // A client's name in one row is told to the model before it acts; a time is no name, nor is a name in two.
    @Test
    fun `the line that alone writes a name of the request is named`() {
        val quotes = candidate(
            "Lavori/Preventivi.md",
            listOf("| Q-36 | Dana Conti | quadro | inviato |", "| Q-37 | Ugo Conti | 10:00 | inviato |")
        )

        assertEquals(
            listOf(quotes.entries.first(), null, null, null),
            listOf("Dana ha detto sì, segnalo", "Conti ha detto sì", "spostalo alle 10:00", "Pia ha detto sì").map {
                askedOf("il preventivo", quotes, it).named()
            }
        )
    }

    // The same measurement: of two notes of a kind, one alone writes what is said.
    @Test
    fun `the note whose lines write what is said is told from the others, and none by what no note writes`() {
        val home = candidate("Casa/Compras.md", listOf("- [ ] fita isolante", "- [ ] sabão em pó"))
        val shop = candidate("Oficina/Compras.md", listOf("- [ ] alicate em aço", "- [ ] sabão"))
        val group = listOf(home, shop)

        assertEquals(
            listOf(shop, null, null),
            listOf("comprei o alicate em aço", "comprei sabão", "anota pregos em aberto").map { said ->
                AskedLine.noteOf("as compras", said, group, group, TODAY)
            }
        )
    }

    private companion object {
        const val TODAY = "2026-11-28"
    }
}
