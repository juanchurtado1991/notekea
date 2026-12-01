package app.notekea.chat.domain.loop.frame

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The sets of notes a task fits alike, found by the notes' own names, and those the names alone settle
 * (`docs/agent-frame.md`): no list of words about what a task means.
 */
class FrameGroupsTest {
    private fun candidate(path: String) = FrameCandidates.Candidate(
        path = RelativePath(value = path),
        gist = "",
        entries = emptyList()
    )

    private val castro = candidate(path = "People/Laura Castro.md")
    private val mendez = candidate(path = "People/Laura Méndez.md")
    private val contacts = candidate(path = "Personal/Contactos.md")
    private val home = candidate(path = "Home/Budget 2026.md")
    private val work = candidate(path = "Work/Budget 2026.md")

    private val dune = candidate(path = "Books/Dune.md")
    private val habits = candidate(path = "Books/Atomic Habits.md")
    private val shown = listOf(castro, mendez, contacts, home, work, dune, habits)

    // Dev, 2026-11-25: of the sets left open across folders by names that differ, none was right to ask.
    @Test
    fun `rivals are notes of one folder or one name, and a meeting with Marco is no rival of Marco`() {
        val marco = candidate(path = "People/Marco Brandt.md")
        val meeting = candidate(path = "Meetings/2026-10-28 Marco Brandt.md")
        val laura = candidate(path = "Contacts/Laura Castro.md")

        assertEquals(
            expected = listOf(
                emptyList(),
                listOf(castro, mendez),
                listOf(castro, laura)
            ),
            actual = listOf(
                FrameGroups.rivalsOf(group = listOf(marco, meeting)),
                FrameGroups.rivalsOf(group = listOf(castro, mendez, meeting)),
                FrameGroups.rivalsOf(group = listOf(castro, laura, home))
            )
        )
    }

    // The code review of 2026-12-01: in a vault with no folders, every two notes were rivals, a person and a
    // meeting with her too.
    @Test
    fun `notes at the vault's root are no rivals by their folder, only by their name`() {
        val marco = candidate(path = "Marco Brandt.md")
        val meeting = candidate(path = "2026-10-28 Marco Brandt.md")
        val namesake = candidate(path = "Clients/Marco Brandt.md")

        assertEquals(
            expected = listOf(emptyList(), listOf(marco, namesake)),
            actual = listOf(
                FrameGroups.rivalsOf(group = listOf(marco, meeting)),
                FrameGroups.rivalsOf(group = listOf(marco, meeting, namesake))
            )
        )
    }

    @Test
    fun `the notes whose names share a word the task writes are a set`() {
        assertEquals(
            expected = listOf(
                listOf(listOf(castro, mendez)),
                listOf(listOf(home, work))
            ),
            actual = listOf(
                FrameGroups.of(task = "what is Laura's phone?", candidates = shown),
                FrameGroups.of(task = "what is the total of the budget?", candidates = shown)
            )
        )
    }

    // The frame alone, 2026-11-18: "the food in the Azores" was open between two notes named Food.
    @Test
    fun `notes sharing one word of several the names write are no set, and one name writing them all is one`() {
        val bank = candidate(path = "Hobbies/Food bank shifts.md")
        val vocabulary = candidate(path = "Japanese/Vocabulary - Food.md")
        val azores = candidate(path = "Travel/Azores trip.md")
        val azoresFood = candidate(path = "Travel/Azores food.md")

        val none = FrameGroups.of(
            task = "the food in the azores",
            candidates = listOf(bank, vocabulary, azores)
        )

        val named = FrameGroups.of(
            task = "the food in the azores",
            candidates = listOf(bank, vocabulary, azores, azoresFood)
        )

        assertEquals(
            expected = listOf(emptyList(), listOf(listOf(azoresFood))),
            actual = listOf(none, named)
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: in "Chris's note", note is a word of Meeting Notes too, so the two
    // Chris made no set and the model picked one.
    @Test
    fun `a name the task writes makes its set alone`() {
        val doyle = candidate(path = "People/Chris Doyle.md")
        val okafor = candidate(path = "People/Chris Okafor.md")
        val minutes = candidate(path = "Work/Meeting Notes.md")

        assertEquals(
            expected = listOf(listOf(doyle, okafor)),
            actual = FrameGroups.of(
                task = "Chris's note",
                candidates = listOf(doyle, okafor, minutes)
            )
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "JM's handover" was no set of Bed 3 JM and Bed 7 JM, as JM has
    // two letters.
    @Test
    fun `initials the task writes make a set of the notes they name`() {
        val three = candidate(path = "Handover/Bed 3 JM.md")
        val seven = candidate(path = "Handover/Bed 7 JM.md")
        val five = candidate(path = "Handover/Bed 5 RT.md")

        assertEquals(
            expected = listOf(listOf(three, seven)),
            actual = FrameGroups.of(
                task = "JM's handover",
                candidates = listOf(three, seven, five)
            )
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "the jonas with the koi" was left open, as koi has three letters;
    // taken from the whole task, "del" told one of two Presupuesto apart.
    @Test
    fun `a word of three letters of what tells the thing apart tells a note apart, one of the rest does not`() {
        fun client(path: String, words: Set<String>) = FrameCandidates.Candidate(
            path = RelativePath(value = path),
            gist = "",
            entries = emptyList(),
            words = words
        )

        val becker = client(
            path = "Clients/Jonas Becker.md",
            words = setOf("the", "koi", "back")
        )

        val wolf = client(
            path = "Clients/Jonas Wolf.md",
            words = setOf("the", "sleeve")
        )

        val group = listOf(becker, wolf)

        assertEquals(
            expected = listOf(listOf(becker), emptyList(), emptyList()),
            actual = listOf(
                FrameGroups.toldOf(
                    task = "the jonas with the koi",
                    which = "with the koi",
                    group = group
                ),
                FrameGroups.toldOf(task = "the koi of the jonas", which = "", group = group),
                FrameGroups.toldOf(task = "the jonas", which = "", group = group)
            )
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "diésel en octubre" made a set of the two Octubre notes, though the
    // fuel log is the note that writes diésel; "note", a word of Meeting Notes, dropped the set of the two Chris.
    @Test
    fun `a set whose notes write none of a word another note writes is not what the task is about`() {
        fun note(path: String, words: Set<String>) = FrameCandidates.Candidate(
            path = RelativePath(value = path),
            gist = "",
            entries = emptyList(),
            words = words
        )

        val deliveries = note(
            path = "Entregas/Octubre.md",
            words = setOf("entregas", "maiz")
        )

        val payments = note(
            path = "Pagos/Octubre.md",
            words = setOf("pagos", "socios")
        )

        val fuel = note(
            path = "Camioneta/Bitácora de combustible.md",
            words = setOf("diesel", "litros")
        )

        val shown = listOf(deliveries, payments, fuel)

        val doyle = note(path = "People/Chris Doyle.md", words = setOf("nurse"))

        val okafor = note(path = "People/Chris Okafor.md", words = setOf("nurse"))

        val minutes = note(
            path = "Work/Meeting Notes.md",
            words = setOf("note", "rota")
        )

        assertEquals(
            expected = listOf(false, true, false),
            actual = listOf(
                FrameGroups.isElsewhere(
                    task = "Chris's note",
                    group = listOf(doyle, okafor),
                    candidates = listOf(doyle, okafor, minutes)
                ),
                FrameGroups.isElsewhere(
                    task = "diésel en octubre",
                    group = listOf(deliveries, payments),
                    candidates = shown
                ),
                FrameGroups.isElsewhere(
                    task = "los pagos de octubre",
                    group = listOf(deliveries, payments),
                    candidates = shown
                )
            )
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "Isabella Cruz got 76 … put it in the gradebook" was open between
    // four gradebooks, one of which lists her; a single word with a capital ("March") tells none apart.
    @Test
    fun `the one note writing a full name the task writes is the one meant, and a single name tells none`() {
        fun book(path: String, words: Set<String>) = FrameCandidates.Candidate(
            path = RelativePath(value = path),
            gist = "",
            entries = emptyList(),
            words = words
        )

        val first = book(
            path = "Classes/Period 1 Gradebook.md",
            words = setOf("isabella", "march", "unit")
        )

        val third = book(
            path = "Classes/Period 3 Gradebook.md",
            words = setOf("isabella", "cruz", "unit")
        )

        val group = listOf(first, third)

        assertEquals(
            expected = listOf(third, null),
            actual = listOf(
                FrameGroups.fullNamedOf(
                    task = "Isabella Cruz got 76 on her retake, put it in the gradebook",
                    group = group
                ),
                FrameGroups.fullNamedOf(
                    task = "the March unit test is in the gradebook",
                    group = group
                )
            )
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: "the retreat" was left to the model, which picked Retreat/Bookings,
    // though one note alone, Blue Mountains Retreat, has the word in its name; "Dr. Abernathy's letter", made a set
    // of her own note, missed the recommendation letters.
    @Test
    fun `the one note whose name writes the task's words is a set of one, not a person's alone`() {
        val retreat = candidate(path = "Retreat/Blue Mountains Retreat.md")
        val bookings = candidate(path = "Retreat/Bookings.md")
        val ruth = candidate(path = "People/Ruth Abernathy.md")
        val letters = candidate(path = "Applications/Recommendation Letters.md")

        assertEquals(
            expected = listOf(listOf(listOf(retreat)), emptyList()),
            actual = listOf(
                FrameGroups.of(
                    task = "the retreat",
                    candidates = listOf(bookings, retreat)
                ),
                FrameGroups.of(
                    task = "Dr. Abernathy's letter",
                    candidates = listOf(ruth, letters)
                )
            )
        )
    }

    // The loop's run of 2026-11-17: "the books budget" was a set of every note in Books.
    @Test
    fun `a folder's word makes no set`() {
        assertEquals(
            expected = listOf(listOf(home, work)),
            actual = FrameGroups.of(
                task = "how much of the books budget is still unspent?",
                candidates = shown
            )
        )
    }

    @Test
    fun `a word of one name or folder the task writes settles the set, and none leaves it to the notes`() {
        assertEquals(
            expected = listOf(castro, work, null),
            actual = listOf(
                FrameGroups.settledOf(
                    task = "what is Laura Castro's email?",
                    group = listOf(castro, mendez)
                ),
                FrameGroups.settledOf(
                    task = "the work budget's total",
                    group = listOf(home, work)
                ),
                FrameGroups.settledOf(
                    task = "the budget's total",
                    group = listOf(home, work)
                )
            )
        )
    }

    // The 12B's blind pool, seeds 10 to 14, 2026-11-30: "el lote" was settled on the one note writing lotes.
    @Test
    fun `a word another name writes in another form settles nothing`() {
        val lots = listOf(
            candidate(path = "Finca/Renovación de lotes.md"),
            candidate(path = "Cosecha/Lote El Higuerón.md"),
            candidate(path = "Cosecha/Lote La Quebrada.md")
        )

        assertEquals(
            expected = null,
            actual = FrameGroups.settledOf(
                task = "poné el status del lote como terminado",
                group = lots
            )
        )
    }

    // The frame alone, 2026-11-18: "mark ADR-015 as accepted" was asked which ADR.
    // The frame alone, 2026-11-18: "pon Jaén 9 como reservado" was open between the flat and its visits.
    @Test
    fun `the one note whose whole name the task writes settles the set, and two do not`() {
        val flat = candidate(path = "Pisos/Jaén 9.md")
        val visits = candidate(path = "Visitas/Visitas Jaén 9.md")

        assertEquals(
            expected = listOf(flat, null),
            actual = listOf(
                FrameGroups.settledOf(
                    task = "pon Jaén 9 como reservado",
                    group = listOf(flat, visits)
                ),
                FrameGroups.settledOf(
                    task = "the budget 2026's total",
                    group = listOf(home, work)
                )
            )
        )
    }

    @Test
    fun `a number of one name the task writes settles the set, and a number of none does not`() {
        val sprints = listOf(
            candidate(path = "Projects/Sprint 46.md"),
            candidate(path = "Projects/Sprint 47.md")
        )

        assertEquals(
            expected = listOf(sprints[1], null),
            actual = listOf(
                FrameGroups.settledOf(task = "rename sprint 47 to Sprint 47 beta", group = sprints),
                FrameGroups.settledOf(
                    task = "add a task to the sprint for 470 users",
                    group = sprints
                )
            )
        )
    }

    // The frame alone, 2026-11-18: "Tomás from the chess club" is the Tomás whose note writes chess.
    @Test
    fun `the notes that write a task word no other writes are told apart, and none tells nothing`() {
        val herrera = FrameCandidates.Candidate(
            path = RelativePath(value = "People/Tomás Herrera.md"),
            gist = "",
            entries = emptyList(),
            words = setOf("tomas", "herrera", "japan", "phone")
        )

        val vargas = herrera.copy(
            path = RelativePath(value = "People/Tomás Vargas.md"),
            words = setOf("tomas", "vargas", "chess", "club", "phone")
        )

        assertEquals(
            expected = listOf(listOf(vargas), emptyList(), emptyList()),
            actual = listOf(
                FrameGroups.toldOf(
                    task = "the phone of Tomás from the chess club",
                    which = "",
                    group = listOf(herrera, vargas)
                ),
                FrameGroups.toldOf(
                    task = "Tomás's phone",
                    which = "",
                    group = listOf(herrera, vargas)
                ),
                // What it quotes is what it writes: Japan tells no Tomás apart.
                FrameGroups.toldOf(
                    task = "add 'Japan photos' to Tomás's note",
                    which = "",
                    group = listOf(herrera, vargas)
                )
            )
        )
    }

    // Dev, 2026-11-24: "my lab budget" was open between Lab/Budget and Travel/Budget, as "lab" has three letters, and
    // "the team budget" between two whose first heading says which is the team's.
    @Test
    fun `a folder of three letters and a note's own title settle the set`() {
        val lab = candidate(path = "Lab/Budget.md")
        val travel = candidate(path = "Travel/Budget.md")
        val admin = candidate(path = "Admin/Budget.md").copy(title = "# Team budget 2026")
        val hiring = candidate(path = "Hiring/Budget.md").copy(title = "# Open roles")

        assertEquals(
            expected = listOf(lab, admin),
            actual = listOf(
                FrameGroups.settledOf(
                    task = "how much of my lab budget is paid?",
                    group = listOf(lab, travel)
                ),
                FrameGroups.settledOf(
                    task = "how much of the team budget is left?",
                    group = listOf(admin, hiring)
                )
            )
        )
    }
}
