package app.notekea.chat.domain.frame

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The sets of notes a task fits alike, found by the notes' own names, and those the names alone settle
 * (`docs/agent-frame.md`): no list of words about what a task means.
 */
class FrameGroupsTest {
    private fun candidate(path: String) = FrameCandidates.Candidate(
        RelativePath(path),
        "",
        emptyList()
    )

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
    fun `notes at the vault's root are no rivals by their folder, only by their name`() {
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

    @Test
    fun `the notes whose names share a word the task writes are a set`() {
        assertEquals(
            listOf(
                listOf(listOf(castro, mendez)),
                listOf(listOf(home, work))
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
            listOf(emptyList(), listOf(listOf(azoresFood))),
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
            listOf(listOf(doyle, okafor)),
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
            listOf(listOf(three, seven)),
            FrameGroups.of(
                "JM's handover",
                listOf(three, seven, five)
            )
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "the jonas with the koi" was left open, as koi has three letters;
    // taken from the whole task, "del" told one of two Presupuesto apart.
    @Test
    fun `a word of three letters of what tells the thing apart tells a note apart, one of the rest does not`() {
        fun client(path: String, words: Set<String>) = FrameCandidates.Candidate(
            RelativePath(path),
            "",
            emptyList(),
            words = words
        )

        val becker = client(
            "Clients/Jonas Becker.md",
            setOf("the", "koi", "back")
        )

        val wolf = client(
            "Clients/Jonas Wolf.md",
            setOf("the", "sleeve")
        )

        val group = listOf(becker, wolf)

        assertEquals(
            listOf(listOf(becker), emptyList(), emptyList()),
            listOf(
                FrameGroups.toldOf(
                    "the jonas with the koi",
                    "with the koi",
                    group
                ),
                FrameGroups.toldOf("the koi of the jonas", "", group),
                FrameGroups.toldOf("the jonas", "", group)
            )
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "diésel en octubre" made a set of the two Octubre notes, though the
    // fuel log is the note that writes diésel; "note", a word of Meeting Notes, dropped the set of the two Chris.
    @Test
    fun `a set whose notes write none of a word another note writes is not what the task is about`() {
        fun note(path: String, words: Set<String>) = FrameCandidates.Candidate(
            RelativePath(path),
            "",
            emptyList(),
            words = words
        )

        val deliveries = note(
            "Entregas/Octubre.md",
            setOf("entregas", "maiz")
        )

        val payments = note(
            "Pagos/Octubre.md",
            setOf("pagos", "socios")
        )

        val fuel = note(
            "Camioneta/Bitácora de combustible.md",
            setOf("diesel", "litros")
        )

        val shown = listOf(deliveries, payments, fuel)

        val doyle = note("People/Chris Doyle.md", setOf("nurse"))

        val okafor = note("People/Chris Okafor.md", setOf("nurse"))

        val minutes = note(
            "Work/Meeting Notes.md",
            setOf("note", "rota")
        )

        assertEquals(
            listOf(false, true, false),
            listOf(
                FrameGroups.isElsewhere(
                    "Chris's note",
                    listOf(doyle, okafor),
                    listOf(doyle, okafor, minutes)
                ),
                FrameGroups.isElsewhere(
                    "diésel en octubre",
                    listOf(deliveries, payments),
                    shown
                ),
                FrameGroups.isElsewhere(
                    "los pagos de octubre",
                    listOf(deliveries, payments),
                    shown
                )
            )
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "Isabella Cruz got 76 … put it in the gradebook" was open between
    // four gradebooks, one of which lists her; a single word with a capital ("March") tells none apart.
    @Test
    fun `the one note writing a full name the task writes is the one meant, and a single name tells none`() {
        fun book(path: String, words: Set<String>) = FrameCandidates.Candidate(
            RelativePath(path),
            "",
            emptyList(),
            words = words
        )

        val first = book(
            "Classes/Period 1 Gradebook.md",
            setOf("isabella", "march", "unit")
        )

        val third = book(
            "Classes/Period 3 Gradebook.md",
            setOf("isabella", "cruz", "unit")
        )

        val group = listOf(first, third)

        assertEquals(
            listOf(third, null),
            listOf(
                FrameGroups.fullNamedOf(
                    "Isabella Cruz got 76 on her retake, put it in the gradebook",
                    group
                ),
                FrameGroups.fullNamedOf(
                    "the March unit test is in the gradebook",
                    group
                )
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
            listOf(listOf(listOf(retreat)), emptyList()),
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

    // The loop's run of 2026-11-17: "the books budget" was a set of every note in Books.
    @Test
    fun `a folder's word makes no set`() {
        assertEquals(
            listOf(listOf(home, work)),
            FrameGroups.of(
                "how much of the books budget is still unspent?",
                shown
            )
        )
    }

    @Test
    fun `a word of one name or folder the task writes settles the set, and none leaves it to the notes`() {
        assertEquals(
            listOf(castro, work, null),
            listOf(
                FrameGroups.settledOf(
                    "what is Laura Castro's email?",
                    listOf(castro, mendez)
                ),
                FrameGroups.settledOf(
                    "the work budget's total",
                    listOf(home, work)
                ),
                FrameGroups.settledOf(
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
            FrameGroups.settledOf(
                "poné el status del lote como terminado",
                lots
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
                FrameGroups.settledOf(
                    "pon Jaén 9 como reservado",
                    listOf(flat, visits)
                ),
                FrameGroups.settledOf(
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
                FrameGroups.settledOf("rename sprint 47 to Sprint 47 beta", sprints),
                FrameGroups.settledOf(
                    "add a task to the sprint for 470 users",
                    sprints
                )
            )
        )
    }

    // The frame alone, 2026-11-18: "Tomás from the chess club" is the Tomás whose note writes chess.
    @Test
    fun `the notes that write a task word no other writes are told apart, and none tells nothing`() {
        val herrera = FrameCandidates.Candidate(
            RelativePath("People/Tomás Herrera.md"),
            "",
            emptyList(),
            words = setOf("tomas", "herrera", "japan", "phone")
        )

        val vargas = herrera.copy(
            RelativePath("People/Tomás Vargas.md"),
            words = setOf("tomas", "vargas", "chess", "club", "phone")
        )

        assertEquals(
            listOf(listOf(vargas), emptyList(), emptyList()),
            listOf(
                FrameGroups.toldOf(
                    "the phone of Tomás from the chess club",
                    "",
                    listOf(herrera, vargas)
                ),
                FrameGroups.toldOf(
                    "Tomás's phone",
                    "",
                    listOf(herrera, vargas)
                ),
                // What it quotes is what it writes: Japan tells no Tomás apart.
                FrameGroups.toldOf(
                    "add 'Japan photos' to Tomás's note",
                    "",
                    listOf(herrera, vargas)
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
                FrameGroups.settledOf(
                    "how much of my lab budget is paid?",
                    listOf(lab, travel)
                ),
                FrameGroups.settledOf(
                    "how much of the team budget is left?",
                    listOf(admin, hiring)
                )
            )
        )
    }
}
