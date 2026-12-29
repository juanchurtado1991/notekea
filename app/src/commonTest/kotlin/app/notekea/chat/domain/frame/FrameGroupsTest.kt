package app.notekea.chat.domain.frame

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The sets of notes a task fits alike, found by the notes' own names, and those the names alone settle; no word list
 * about what a task means.
 */
class FrameGroupsTest {
    private val castro = candidate("People/Laura Castro.md")
    private val mendez = candidate("People/Laura Méndez.md")
    private val contacts = candidate("Personal/Contactos.md")
    private val home = candidate("Home/Budget 2026.md")
    private val work = candidate("Work/Budget 2026.md")

    private val dune = candidate("Books/Dune.md")
    private val habits = candidate("Books/Atomic Habits.md")
    private val shown = listOf(castro, mendez, contacts, home, work, dune, habits)

    // Dev, 2026-11-25: of the sets left open across folders by names that differ, none was right to ask.
    @Test
    fun `rivals are notes of one folder or one name, and a meeting with Marco is no rival of Marco`() {
        val marco = candidate("People/Marco Brandt.md")
        val meeting = candidate("Meetings/2026-10-28 Marco Brandt.md")
        val laura = candidate("Contacts/Laura Castro.md")

        assertEquals(
            listOf(
                emptyList(),
                listOf(castro, mendez),
                listOf(castro, laura)
            ),
            listOf(
                FrameGroups.rivalsOf(listOf(marco, meeting)),
                FrameGroups.rivalsOf(listOf(castro, mendez, meeting)),
                FrameGroups.rivalsOf(listOf(castro, laura, home))
            )
        )
    }

    // The code review of 2026-12-01: in a vault with no folders, every two notes were rivals, a person and a
    // meeting with her too.
    @Test
    fun `at the vault's root a meeting with a person is no rival of them, only a note of their name is`() {
        val marco = candidate("Marco Brandt.md")
        val meeting = candidate("2026-10-28 Marco Brandt.md")
        val namesake = candidate("Clients/Marco Brandt.md")

        assertEquals(
            listOf(emptyList(), listOf(marco, namesake)),
            listOf(
                FrameGroups.rivalsOf(listOf(marco, meeting)),
                FrameGroups.rivalsOf(listOf(marco, meeting, namesake))
            )
        )
    }

    // The review of 2026-12-23: in a vault with no folders the model picked between two Lauras, and nobody was asked.
    @Test
    fun `two people at the vault's root are rivals, as two meetings with one are, never a meeting and a person`() {
        val gomez = candidate("Laura Gómez.md")
        val perez = candidate("Laura Pérez.md")
        val meeting = candidate("2026-10-28 Laura Gómez.md")

        val later = candidate("2026-11-04 Laura Gómez.md")

        assertEquals(
            listOf(listOf(gomez, perez), listOf(gomez, perez), listOf(meeting, later)),
            listOf(
                FrameGroups.rivalsOf(listOf(gomez, perez)),
                FrameGroups.rivalsOf(listOf(gomez, perez, meeting)),
                FrameGroups.rivalsOf(listOf(gomez, meeting, later))
            )
        )
    }

    @Test
    fun `the notes whose names share a word the task writes are a set`() {
        assertEquals(
            listOf(
                listOf(castro, mendez),
                listOf(home, work)
            ),
            listOf(
                FrameGroups.of("what is Laura's phone?", shown),
                FrameGroups.of("what is the total of the budget?", shown)
            )
        )
    }

    // The frame alone, 2026-11-18: "the food in the Azores" was open between two notes named Food.
    @Test
    fun `notes sharing one word of several the names write are no set, and one name writing them all is one`() {
        val bank = candidate("Hobbies/Food bank shifts.md")
        val vocabulary = candidate("Japanese/Vocabulary - Food.md")
        val azores = candidate("Travel/Azores trip.md")
        val azoresFood = candidate("Travel/Azores food.md")

        val none = FrameGroups.of(
            "the food in the azores",
            listOf(bank, vocabulary, azores)
        )

        val named = FrameGroups.of(
            "the food in the azores",
            listOf(bank, vocabulary, azores, azoresFood)
        )

        assertEquals(
            listOf(null, listOf(azoresFood)),
            listOf(none, named)
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: in "Chris's note", note is a word of Meeting Notes too, so the two
    // Chris made no set and the model picked one.
    @Test
    fun `a name the task writes makes its set alone`() {
        val doyle = candidate("People/Chris Doyle.md")
        val okafor = candidate("People/Chris Okafor.md")
        val minutes = candidate("Work/Meeting Notes.md")

        assertEquals(
            listOf(doyle, okafor),
            FrameGroups.of(
                "Chris's note",
                listOf(doyle, okafor, minutes)
            )
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "JM's handover" was no set of Bed 3 JM and Bed 7 JM, as JM has
    // two letters.
    @Test
    fun `initials the task writes make a set of the notes they name`() {
        val three = candidate("Handover/Bed 3 JM.md")
        val seven = candidate("Handover/Bed 7 JM.md")
        val five = candidate("Handover/Bed 5 RT.md")

        assertEquals(
            listOf(three, seven),
            FrameGroups.of(
                "JM's handover",
                listOf(three, seven, five)
            )
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "the retreat" was left to the model, which picked Retreat/Bookings,
    // though one note alone, Blue Mountains Retreat, has the word in its name; "Dr. Abernathy's letter", made a set
    // of her own note, missed the recommendation letters.
    @Test
    fun `the one note whose name writes the task's words is a set of one, not a person's alone`() {
        val retreat = candidate("Retreat/Blue Mountains Retreat.md")
        val bookings = candidate("Retreat/Bookings.md")
        val ruth = candidate("People/Ruth Abernathy.md")
        val letters = candidate("Applications/Recommendation Letters.md")

        assertEquals(
            listOf(listOf(retreat), null),
            listOf(
                FrameGroups.of(
                    "the retreat",
                    listOf(bookings, retreat)
                ),
                FrameGroups.of(
                    "Dr. Abernathy's letter",
                    listOf(ruth, letters)
                )
            )
        )
    }

    // The batch of 2026-12-26: the task of the trip's note was looked for in the note called Tasks.
    @Test
    fun `a line's words that another note writes in one line are not of the note named by the rest of them`() {
        val tasks = candidate("Guides/Task.md", listOf("- [ ] An open task"))
        val trip = candidate("Trips/Oaxaca.md", listOf("- [ ] Reserve the ferry", "- [ ] Pack"))
        val lista = candidate("Lista.md", listOf("- [ ] Llamar al fontanero"))
        val casa = candidate("Casa.md", listOf("- [ ] Pintar la valla"))

        val sets = listOf(
            "the reserve the ferry task" to listOf(tasks, trip),
            "pintar la valla de la lista" to listOf(lista, casa),
            "llamar al fontanero de la lista" to listOf(lista, casa),
            "the ferry permit task" to listOf(tasks, trip)
        )

        assertEquals(
            listOf(null to null, null to null, listOf(lista) to lista, listOf(tasks) to tasks),
            sets.map { (said, notes) ->
                FrameGroups.of(said, notes, isItem = true, isChange = true) to
                    FrameGroups.aloneOf(said, notes, isLineChange = true)
            }
        )

        // A question changes nothing: the note its words name is read.
        assertEquals(
            listOf(tasks),
            FrameGroups.of("the reserve the ferry task", listOf(tasks, trip), isItem = true)
        )
    }

    // "Plan" is no "planta", and no list of endings tells it so in every language: alike opens, and settles nothing.
    @Test
    fun `names that write the task's word only alike are in the set, and one alone makes none`() {
        val lunch = candidate("Küche/Rezepte Mittag.md")
        val dinner = candidate("Küche/Rezepte Abend.md")
        val plants = candidate("Garden/Planta.md")
        val luisa = candidate("People/Luisa Gil.md")
        val luis = candidate("People/Luis Mora.md")

        assertEquals(
            listOf(listOf(lunch, dinner), null, listOf(luis, luisa)),
            listOf(
                FrameGroups.of("das Rezept", listOf(lunch, dinner)),
                FrameGroups.of("my plan", listOf(plants)),
                FrameGroups.of("Luis's note", listOf(luis, luisa))
            )
        )
    }

    @Test
    fun `a note is not told from another by a word its name has only alike, in any language`() {
        val sets = listOf(
            "the garden plan" to listOf(candidate("Home/Garden planta.md"), candidate("Home/Garden shed.md")),
            "el plan de la casa" to listOf(candidate("Obra/Casa planta.md"), candidate("Obra/Casa pintura.md"))
        )

        assertEquals(
            List(2) { null to null },
            sets.map { (said, notes) -> FrameGroups.of(said, notes) to FrameGroups.aloneOf(said, notes) }
        )
    }

    // The review of 2026-12-26: "Rechnung" was settled on the one name that writes it so, and nobody was asked.
    @Test
    fun `a name that inflects the task's word stays in the choice beside one that writes it as it is`() {
        val sets = listOf(
            "die Rechnung" to listOf(candidate("Haus/Rechnung Strom.md"), candidate("Haus/Rechnungen 2026.md")),
            "the order" to listOf(candidate("Shop/Order.md"), candidate("Shop/Orders.md"))
        )

        assertEquals(
            sets.map { (_, notes) -> notes to null },
            sets.map { (said, notes) -> FrameGroups.of(said, notes) to FrameGroups.oneNamedBy(said, notes) }
        )
    }

    // The loop's run of 2026-11-17: "the books budget" was a set of every note in Books.
    @Test
    fun `a folder's word makes no set`() {
        assertEquals(
            listOf(home, work),
            FrameGroups.of(
                "how much of the books budget is still unspent?",
                shown
            )
        )
    }

    @Test
    fun `a word of one name or folder the task writes settles the set, and none settles nothing`() {
        assertEquals(
            listOf(castro, work, null),
            listOf(
                FrameGroups.oneNamedBy(
                    "what is Laura Castro's email?",
                    listOf(castro, mendez)
                ),
                FrameGroups.oneNamedBy(
                    "the work budget's total",
                    listOf(home, work)
                ),
                FrameGroups.oneNamedBy(
                    "the budget's total",
                    listOf(home, work)
                )
            )
        )
    }

    // The 12B's blind pool, seeds 10 to 14, 2026-11-30: "el lote" was settled on the one note writing lotes.
    @Test
    fun `a word another name writes in another form settles nothing`() {
        val lots = listOf(
            candidate("Finca/Renovación de lotes.md"),
            candidate("Cosecha/Lote El Higuerón.md"),
            candidate("Cosecha/Lote La Quebrada.md")
        )

        assertEquals(
            null,
            FrameGroups.oneNamedBy(
                "poné el status del lote como terminado",
                lots
            )
        )
    }

    @Test
    fun `a note whose whole name the task writes only in another form is not settled on, in any language`() {
        val bills = listOf(candidate("Haus/Rechnungen.md"), candidate("Haus/Rechnung Strom.md"))
        val orders = listOf(candidate("Shop/Orders.md"), candidate("Shop/Order Milan.md"))

        assertEquals(
            listOf(null, bills.first(), null),
            listOf(
                FrameGroups.oneNamedBy("die Rechnung", bills),
                FrameGroups.oneNamedBy("die Rechnungen", bills),
                FrameGroups.oneNamedBy("the order", orders)
            )
        )
    }

    // The frame alone, 2026-11-18: "mark ADR-015 as accepted" was asked which ADR.
    // The frame alone, 2026-11-18: "pon Jaén 9 como reservado" was open between the flat and its visits.
    @Test
    fun `the one note whose whole name the task writes settles the set, and two do not`() {
        val flat = candidate("Pisos/Jaén 9.md")
        val visits = candidate("Visitas/Visitas Jaén 9.md")

        assertEquals(
            listOf(flat, null),
            listOf(
                FrameGroups.oneNamedBy(
                    "pon Jaén 9 como reservado",
                    listOf(flat, visits)
                ),
                FrameGroups.oneNamedBy(
                    "the budget 2026's total",
                    listOf(home, work)
                )
            )
        )
    }

    @Test
    fun `a number of one name the task writes settles the set, and a number of none does not`() {
        val sprints = listOf(
            candidate("Projects/Sprint 46.md"),
            candidate("Projects/Sprint 47.md")
        )

        assertEquals(
            listOf(sprints[1], null),
            listOf(
                FrameGroups.oneNamedBy("rename sprint 47 to Sprint 47 beta", sprints),
                FrameGroups.oneNamedBy(
                    "add a task to the sprint for 470 users",
                    sprints
                )
            )
        )
    }

    // Dev, 2026-11-24: "my lab budget" was open between Lab/Budget and Travel/Budget, as "lab" has three letters, and
    // "the team budget" between two whose first heading says which is the team's.
    @Test
    fun `a folder of three letters and a note's own title settle the set`() {
        val lab = candidate("Lab/Budget.md")
        val travel = candidate("Travel/Budget.md")
        val admin = candidate(path = "Admin/Budget.md").copy(title = "# Team budget 2026")
        val hiring = candidate(path = "Hiring/Budget.md").copy(title = "# Open roles")

        assertEquals(
            listOf(lab, admin),
            listOf(
                FrameGroups.oneNamedBy(
                    "how much of my lab budget is paid?",
                    listOf(lab, travel)
                ),
                FrameGroups.oneNamedBy(
                    "how much of the team budget is left?",
                    listOf(admin, hiring)
                )
            )
        )
    }
}
