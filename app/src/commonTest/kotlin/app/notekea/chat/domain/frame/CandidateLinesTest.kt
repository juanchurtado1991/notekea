package app.notekea.chat.domain.frame

import app.notekea.chat.domain.guards.ChangedLines
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** The lines of a note a request may be about, told from one another by its own words. */
class CandidateLinesTest {
    private fun fits(said: String, note: FrameCandidates.Candidate): List<FrameEntry> =
        FrameOffer.of(askedOf(said, note).fitting(), TODAY) { it.line }

    private fun askedOf(
        thing: String,
        note: FrameCandidates.Candidate,
        rest: String = "",
        others: List<FrameCandidates.Candidate> = emptyList(),
        same: Set<Pair<String, String>> = emptySet()
    ) = CandidateLines.of(Wording(thing, rest), note, others + note, TODAY, sameWords = SameWords.same(same))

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
    // A name that only opens the sentence is not read as one, so a common "Lena" there leaves every row open.
    @Test
    fun `a line is told by any word of the request, unless another writes them all`() {
        val fees = candidate(
            "Clases/Pagos.md",
            listOf("| Lena Ortiz | 250 | falta |", "| Marta Ruiz | 250 | falta |", "| Lena Vidal | 90 | pagado |")
        )

        fun rivals(rest: String, line: Int) = askedOf("el pago", fees, rest).rivalsOf(fees.entries[line])

        assertEquals(
            listOf(
                emptyList(),
                fees.entries.drop(2),
                fees.entries.drop(1),
                fees.entries.drop(1),
                fees.entries.take(2)
            ),
            listOf(
                rivals("Lena Ortiz ha hecho el pago", 0),
                rivals("el pago lo ha hecho Lena", 0),
                rivals("Lena ha hecho el pago", 0),
                rivals("ha llegado el pago", 0),
                rivals("ha llegado el pago", 2)
            )
        )
    }

    // The measurements of 2026-12-26: "la visita", in no line, was settled on the only one that writes "la", and one
    // order of three on the one that writes "the". No count tells such a word from "gym", so that is asked about too.
    @Test
    fun `a short word tells no line, however it is written, in any language`() {
        val visits = candidate("Obra/Agenda.md", listOf("- 09:15 Entrega de la madera", "- 10:00 Medir escalera"))
        val orders = candidate("Studio/Einkauf.md", listOf("- Matten bestellt", "- Gurte für die Halle bestellt"))
        val classes = candidate("Sport/Week.md", listOf("- Gym class 30", "- Yoga for the class 40"))

        assertEquals(
            listOf(visits.entries, orders.entries, orders.entries, classes.entries, classes.entries.drop(1)),
            listOf(
                askedOf("la visita", visits).fitting(),
                askedOf("die Ware, bestellt", orders).fitting(),
                askedOf("Die Ware, bestellt", orders).fitting(),
                askedOf("the gym class", classes).fitting(),
                askedOf("the yoga class", classes).fitting()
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

    // The conversations of 2026-12-27: "garden spend is now 180, update the 2026 budget table" asked which row.
    @Test
    fun `a line the request says whole is told from those it does not, in any language`() {
        val rows = listOf("| Garden | 300 | 120 |", "| Kitchen | 4500 | 0 |", "| Garden shed | 90 | 20 |")
        val budget = candidate("Projects/Budget 2026.md", rows.take(2))
        val sheds = candidate("Projects/Budget 2026.md", rows)
        val kosten = candidate("Huis/Begroting.md", listOf("| Tuin | 300 |", "| Keuken | 4500 |"))
        val plants = candidate("Projects/Garden plan.md", listOf("- garden bed 1", "- garden bed 2", "- tuin, bed 3"))
        val said = "garden spend is now 180, update the 2026 budget table"
        val table = "the 2026 budget table"

        assertEquals(
            listOf(emptyList(), sheds.entries.drop(2), emptyList(), budget.entries.drop(1)),
            listOf(
                askedOf(table, budget, said, listOf(plants)).rivalsOf(budget.entries[0]),
                askedOf(table, sheds, said, listOf(plants)).rivalsOf(sheds.entries[0]),
                askedOf("de begroting", kosten, "tuin is nu 180, werk de begroting bij", listOf(plants))
                    .rivalsOf(kosten.entries[0]),
                askedOf(table, budget, "put 180 in the 2026 budget table", listOf(plants)).rivalsOf(budget.entries[0])
            )
        )
    }

    // A reading of 2026-12-27: "with" settled the oven's line for the fridge, and nobody was asked.
    @Test
    fun `a line is not told by a small word of it, and two said whole are rivals, in any language`() {
        val kitchen = candidate("Home/Kitchen budget.md", listOf("- Refrigerator 700", "- Oven with hood 400"))
        val cocina = candidate("Casa/Presupuesto.md", listOf("- Nevera 700", "- Horno para pan 400"))
        val both = candidate("Home/Money.md", listOf("- Rent 700", "- Food 400", "- Trips 90"))
        val calls = candidate("Work/Calls.md", listOf("- tea with Ana", "- pan para Bo", "- go with Cy", "- té para D"))

        assertEquals(
            listOf(kitchen.entries.take(1), cocina.entries.take(1), listOf(both.entries[1])),
            listOf(
                askedOf("the fridge price", kitchen, "the fridge price is 650 with the discount", listOf(calls))
                    .rivalsOf(kitchen.entries[1]),
                askedOf("el frigorífico", cocina, "el frigorífico baja a 650 para enero", listOf(calls))
                    .rivalsOf(cocina.entries[1]),
                askedOf("the note", both, "rent and food go up, change the note").rivalsOf(both.entries[0])
            )
        )
    }

    @Test
    fun `a thing in a note said by its title is told by no common word of the request, in any language`() {
        val paint = candidate("Projects/Budget 2026.md", listOf("- Paint with primer 40", "- Paint for the door 60"))
        val calls = candidate("Work/Calls.md", listOf("- tea with Ana", "- lunch with Bo", "- walk with Cy"))
        val pintura = candidate("Obras/Presupuesto.md", listOf("- Pintura para la puerta", "- Pintura blanca"))
        val citas = candidate("Casa/Citas.md", listOf("- taza para Ana", "- libro para Bo", "- pan para Cy"))

        assertEquals(
            listOf(paint.entries.drop(1), pintura.entries.drop(1)),
            listOf(
                askedOf("the paint in the 2026 budget", paint, "swap the paint with a cheaper one", listOf(calls))
                    .rivalsOf(paint.entries[0]),
                askedOf("la pintura del presupuesto", pintura, "cambia la pintura para ahorrar", listOf(citas))
                    .rivalsOf(pintura.entries[0])
            )
        )
    }

    // The pools of 2026-12-28: a line was changed with nothing asked, as it alone wrote the word of the title.
    @Test
    fun `a word of the note's title tells no line, and one beside it does, in any language`() {
        val drills = candidate("Boat/Drills.md", listOf("- Rope drill 10:00", "- Pier 14:00", "- Lunch 16:00"))
        val crew = drills.copy(path = RelativePath("Boat/Crew.md"), title = "# Crew and drills")
        val team = candidate("Boot/Team.md", listOf("- Probe Hafen 10:00", "- Bootshaus 14:00"))
            .copy(title = "# Team und Proben")

        fun rivals(thing: String, rest: String, note: FrameCandidates.Candidate) =
            askedOf(thing, note, rest).rivalsOf(note.entries.first())

        assertEquals(
            listOf(drills.entries.drop(1), crew.entries.drop(1), team.entries.drop(1)) + List(3) { emptyList() },
            listOf(
                rivals("the drill", "move the drill to Friday", drills),
                rivals("the drill", "move the drill to Friday", crew),
                rivals("die Probe", "verschieb die Probe auf Freitag", team),
                rivals("the rope drill", "move the rope drill to Friday", drills),
                rivals("the rope drill", "move the rope drill to Friday", crew),
                rivals("die Probe am Hafen", "verschieb die Probe am Hafen auf Freitag", team)
            )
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
            listOf("ha detto sì Dana", "ha detto sì Conti", "spostalo alle 10:00", "ha detto sì Pia").map {
                askedOf("il preventivo", quotes, it).named()
            }
        )
    }

    // The review of 2026-12-26: "Mark the invoice as paid" was told to the model as Mark's.
    @Test
    fun `the first word of a sentence is no name, and one written so inside it is, as a code is anywhere`() {
        val bills = candidate("Work/Bills.md", listOf("- Mark's hosting 40", "- Ana's hosting 50", "- B-07 domain 12"))
        val said = listOf(
            "Mark the invoice as paid",
            "It came. Mark it as paid",
            "Mark the invoice of Mark as paid",
            "¿Ana ya pagó?",
            "ya pagó Ana",
            "B-07 is paid"
        )

        assertEquals(
            listOf(null, null, bills.entries[0], null, bills.entries[1], bills.entries[2]),
            said.map { askedOf("the invoice", bills, it).named() }
        )
    }

    // The review of 2026-12-28: the verb that opens the request told the line of a thing called so.
    @Test
    fun `the first word of a sentence tells no line, unless it is of the thing or a code`() {
        val fees = candidate("Tienda/Pagos.md", listOf("- Marca blanca 40", "- Envío 50", "- B-07 dominio 12"))
        val said = listOf("Marca el recibo como hecho", "ya llegó. marca el recibo como hecho", "B-07 está hecho")

        assertEquals(
            List(3) { fees.entries.drop(1) } + List(2) { emptyList() },
            said.map { askedOf("el recibo", fees, it).rivalsOf(fees.entries[0]) } +
                listOf(
                    askedOf("Marca blanca", fees, "Marca blanca ya no va").rivalsOf(fees.entries[0]),
                    askedOf("el recibo", fees, said.last()).rivalsOf(fees.entries[2])
                )
        )
    }

    // The same review: "The" was a word of the thing that no line writes, so its line was never settled on.
    @Test
    fun `an article written with its capital is no word of the thing, and a short name is`() {
        val day = candidate("Vie/Jour.md", listOf("- 10:00 courses", "- 12:00 Léa, dentiste", "- 15:00 Zoé, dentiste"))
        val said = listOf("Les courses" to 0, "The courses" to 0, "le dentiste de Zoé" to 2, "le dentiste de Zoé" to 1)

        assertEquals(
            listOf(true, true, true, false),
            said.map { (thing, line) -> askedOf(thing, day, "$thing sera à 11:00").isWhole(day.entries[line]) }
        )
    }

    // The last review: "Ana" has three letters and opens the sentence, so Bob's invoice was all the thing said.
    @Test
    fun `a short name that opens the thing is a word of it when the notes write it as one, and an article is not`() {
        val bills = candidate("Work/Bills.md", listOf("- Bob invoice 50", "- Ana hosting 40"))
        val poster = candidate("Arbejde/Regninger.md", listOf("- Bo faktura 50", "- Ida hosting 40"))
        val day = candidate("Home/Day.md", listOf("- The gym 9:00", "- 10:00 dentist"))
        val other = candidate("Home/Rent.md", listOf("- pay the rent"))

        val ana = askedOf("Ana's invoice", bills, "Ana's invoice is paid")
        val ida = askedOf("Ida's faktura", poster, "Ida's faktura er betalt")
        val dentist = askedOf("The dentist", day, "The dentist is now at 11:00", listOf(other))

        assertEquals(
            listOf(false to bills.entries.drop(1), false to poster.entries.drop(1), true to emptyList()),
            listOf(ana to bills.entries[0], ida to poster.entries[0], dentist to day.entries[1]).map { (asked, line) ->
                asked.isWhole(line) to asked.rivalsOf(line)
            }
        )
    }

    @Test
    fun `the line of a short name that opens the thing is told from the others`() {
        val shifts = candidate("Work/Shifts.md", listOf("- Mon Ana", "- Tue Bob"))
        val asked = askedOf("Ana's shift", shifts, "Ana's shift moves to Friday")

        assertEquals(listOf(emptyList(), shifts.entries.take(1)), shifts.entries.map { asked.rivalsOf(it) })
    }

    // "Luisa" is alike "Luis" as Berta is "Bertas": which it is, the person says, though all else tells the line.
    @Test
    fun `a line that writes a name only alike is in doubt, in any language, and one alone is not settled`() {
        val visits = candidate("Clinic/Log.md", listOf("- Visita de Luisa", "- Llamada a Ana"))
        val calls = candidate("Praxis/Plan.md", listOf("- Anruf Paula", "- Termin Uwe"))
        val alone = candidate("Clinic/Log.md", listOf("- Luisa 10:00"))

        assertEquals(
            listOf(visits.entries.drop(1), calls.entries.drop(1)),
            listOf(
                askedOf("la visita de Luis", visits).rivalsOf(visits.entries.first()),
                askedOf("Paulas Anruf", calls).rivalsOf(calls.entries.first())
            )
        )

        assertEquals(
            listOf(false, true),
            listOf("Luis", "Luisa").map { askedOf(it, alone).isWhole(alone.entries.single()) }
        )
    }

    // The review of 2026-12-27: "mark" is alike "market", and every row was asked about.
    @Test
    fun `the word that opens a request is no name, nor is one alike a word it writes, in any language`() {
        val stalls = candidate("Shop/Rent.md", listOf("- Farmers market 40", "- Bakery 90"))
        val oil = candidate("Coche/Tareas.md", listOf("- Cambiar aceite, lunes", "- Lavar el coche"))
        val week = candidate("Home/Week.md", listOf("- Movers, Monday", "- Dentist"))

        val told = listOf(
            askedOf("the farmers market row", stalls, "Mark the farmers market row as paid") to stalls,
            askedOf("el aceite", oil, "Cambia el aceite al viernes") to oil,
            askedOf("the movers", week, "Move the movers to Friday") to week
        )

        assertEquals(List(3) { emptyList() }, told.map { (asked, note) -> asked.rivalsOf(note.entries.first()) })
        assertEquals(true, told[1].first.isWhole(oil.entries.first()))
    }

    // The same review: the heading of every appointment was a name written alike in each.
    @Test
    fun `a word that is the heading's in another form tells none of its lines apart, in any language`() {
        val visits = candidate(
            "Praxis/Woche.md",
            listOf("- Zahnarzt 10:00", "- Augenarzt 12:00"),
            mapOf("- Zahnarzt 10:00" to "## Termine", "- Augenarzt 12:00" to "## Termine")
        )

        val bills = candidate(
            "Casa/Gastos.md",
            listOf("- Luz 45", "- Agua 30"),
            mapOf("- Luz 45" to "## Facturas", "- Agua 30" to "## Facturas")
        )

        val visit = "den Zahnarzt Termin"
        val bill = "la Factura de la Luz"

        val asked = listOf(
            askedOf(visit, visits, "Verschiebe $visit auf 11:00", same = setOf("termin" to "termine")) to visits,
            askedOf(bill, bills, "Pon $bill en 60", same = setOf("factura" to "facturas")) to bills
        ).map { (asked, note) -> note.entries.first().let { asked.rivalsOf(it) to asked.isWhole(it) } }

        assertEquals(List(2) { emptyList<FrameEntry>() to true }, asked)
    }

    // "luis", with no capital, was settled on Luisa, and never asked about: in its line alone, or beside another word.
    @Test
    fun `a line that has a word of the thing only alike is told from none, capital or not, in any language`() {
        val moves = candidate("Clinic/Log.md", listOf("- Luisa 10:00", "- Marta 12:00"))
        val payments = candidate("Casa/Caja.md", listOf("- Pago Luisa 40", "- Agua 30"))
        val calls = candidate("Büro/Heute.md", listOf("- anruf paula", "- einkauf"))

        val asked = listOf(
            askedOf("luis", moves, "move luis to 11:00") to moves,
            askedOf("el pago de luis", payments, "marca el pago de luis") to payments,
            askedOf("den anruf paulas", calls, "hak den anruf paulas ab") to calls,
            askedOf("el pago de luisa", payments, "marca el pago de luisa") to payments
        ).map { (asked, note) -> note.entries.first().let { asked.isWhole(it) to asked.rivalsOf(it) } }

        assertEquals(
            listOf(moves, payments, calls).map { false to it.entries.drop(1) } + (true to emptyList()),
            asked
        )
    }

    // The same review: "- Pan 1" was asked about beside the only line that writes a tomato.
    @Test
    fun `a word said to be the line's in another form is written by it as by any that has it, in any language`() {
        val shop = candidate("Casa/Compra.md", listOf("- Tomate 2 kg", "- Pan 1"))
        val both = candidate("Casa/Compra.md", listOf("- Tomate 2 kg", "- Pan 1", "- Salsa de tomates 1"))
        val food = candidate("Home/Food.md", listOf("- tomato, basil", "- tomatoes, mint"))
        val said = "cambia los tomates a 3 kg"
        val same = setOf("tomates" to "tomate", "tomatoes" to "tomato")

        assertEquals(
            listOf(emptyList(), both.entries.drop(2), emptyList()),
            listOf(
                askedOf("los tomates", shop, said, same = same).rivalsOf(shop.entries.first()),
                askedOf("los tomates", both, said, same = same).rivalsOf(both.entries.first()),
                askedOf("tomatoes with basil plants", food, same = same).rivalsOf(food.entries.first())
            )
        )
    }

    // A cold reading of 2026-12-27: "move Luis" asked, though one line writes the name as it is.
    @Test
    fun `a line that writes a word as it is said is it beside one that has it only alike, in any language`() {
        val people = candidate("Clinic/Log.md", listOf("- Luis", "- Luisa"))
        val bills = candidate("Büro/Offen.md", listOf("- Rechnung Strom", "- Rechnungen 2026"))
        val visits = candidate("Studio/Agenda.md", listOf("- Visita Ana", "- Visitas Ana, junio"))

        val asked = listOf("Luis" to people, "die Rechnung" to bills, "la visita de Ana" to visits)
            .map { (said, note) -> askedOf(said, note, "mira $said") to note.entries }

        assertEquals(
            asked.map { (_, lines) -> listOf(lines.take(1), emptyList(), lines.take(1)) },
            asked.map { (asked, lines) -> listOf(asked.fitting(), asked.rivalsOf(lines[0]), asked.rivalsOf(lines[1])) }
        )
    }

    // The same reading: the new value was a name alike the line's, and every line was asked about.
    @Test
    fun `a new value alike a word of the line leaves it told, and names no line, in any language`() {
        val rounds = candidate("Work/Rounds.md", listOf("- milk run: Luisa", "- bread run: Marta"))
        val tours = candidate("Travail/Semaine.md", listOf("- tournée du lait : Paula", "- tournée du pain : Marc"))

        val asked = listOf(
            askedOf("the milk run", rounds, "Give the milk run to Luis") to rounds,
            askedOf("la tournée du lait", tours, "Donne la tournée du lait à Paul") to tours
        )

        assertEquals(
            List(2) { emptyList<FrameEntry>() to null },
            asked.map { (asked, note) -> asked.rivalsOf(note.entries.first()) to asked.named() }
        )
    }

    // The same reading: "to 3" was the 3 of 3:30, and that call was changed with the other unasked.
    @Test
    fun `an hour in the thing finds its line, and one a line is moved to is no part of another's`() {
        val calls = candidate("Work/Calls.md", listOf("- 3:30 call Ana", "- 5:00 call Leo"))
        val moved = askedOf("the call", calls, "move the call to 3")

        assertEquals(
            listOf(calls.entries.drop(1), calls.entries.drop(1)),
            listOf(moved.rivalsOf(calls.entries.first()), fits("the call at 5", calls))
        )
    }

    @Test
    fun `a name opening the request is in doubt too, and a line of a name said is not of one alike`() {
        val visits = candidate("Clinic/Log.md", listOf("- Visit Luisa", "- Call Ana"))
        val week = candidate("Praxis/Woche.md", listOf("- Besuch Paula", "- Anruf Uwe"))
        val both = "verschieb den Besuch von Paula hinter den von Paulas Bruder"

        assertEquals(
            listOf(visits.entries.drop(1), emptyList()),
            listOf(
                askedOf("Luis's visit", visits, "Luis's visit is cancelled").rivalsOf(visits.entries.first()),
                askedOf("den Besuch von Paula", week, both).rivalsOf(week.entries.first())
            )
        )
    }

    // The same review: "the garage invoice", between a garage door and a plumber's invoice, was either unasked.
    @Test
    fun `a line is not told from one that writes a word of the thing it does not, in any language`() {
        val home = candidate("Home/Jobs.md", listOf("- garage door repair", "- plumber invoice", "- paint the fence"))
        val casa = candidate("Casa/Lavori.md", listOf("- porta cantina", "- fattura idraulico", "- fattura cantina"))
        val garage = askedOf("the garage invoice", home, "take the garage invoice off")
        val cellar = askedOf("la fattura della cantina", casa, "togli la fattura della cantina")

        assertEquals(
            listOf(home.entries.slice(1..1), home.entries.take(1), emptyList()),
            listOf(
                garage.rivalsOf(home.entries[0]),
                garage.rivalsOf(home.entries[1]),
                cellar.rivalsOf(casa.entries[2])
            )
        )
    }

    // The second measurement, 2026-12-26: the visit of the day said was asked about with one that writes its place.
    @Test
    fun `a line of the day or the name said is told from one that writes only another word of the thing`() {
        val visits = candidate("Home/Visits.md", listOf("- 2026-11-28 10:00 plumber", "- 2026-12-12 9:00 lease signed"))
        val obra = candidate("Casa/Agenda.md", listOf("- Ana reunião 11:30", "- telhado: obra às 8:00"))
        val both = candidate("Casa/Agenda.md", listOf("- Ana reunião 11:30", "- Ana telhado 8:00"))
        val plumber = "my 2026-11-28 plumber appointment on the lease"
        val roof = "a reunião da Ana sobre o telhado"

        fun rivals(thing: String, note: FrameCandidates.Candidate) = note.entries.map {
            askedOf(thing, note, "$MOVE $thing").rivalsOf(it)
        }

        assertEquals(
            listOf(
                listOf(emptyList(), visits.entries.take(1)),
                listOf(emptyList(), obra.entries.take(1)),
                listOf(both.entries.drop(1), both.entries.take(1))
            ),
            listOf(rivals(plumber, visits), rivals(roof, obra), rivals(roof, both))
        )
    }

    @Test
    fun `of two lines a change writes alike in another, the one chosen is it`() {
        val woche = candidate("Praxis/Plan.md", listOf("- 9:00 Besuch bei Greta", "- 11:00 Besuch bei Uwe"))

        val copied = woche.entries.map { chosen ->
            val said = Wording("den Besuch", "verschieb den Besuch")
            val lines = CandidateLines.of(said, woche, listOf(woche), TODAY, setOf(chosen))
            ChangedLines.copiedIn(lines, "## Woche", "## Woche - 16:30 Besuch")
        }

        assertEquals(woche.entries, copied)
    }

    private companion object {
        const val MOVE = "move"
        const val TODAY = "2026-11-28"
    }
}
