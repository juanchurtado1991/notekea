package app.notekea.chat.domain.skill

import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What a vault tells the chat about itself: its instructions note, and the person's own skills beside the app's. */
class VaultGuideTest {
    private val store = FakeNoteContentStore()
    private val guide = VaultGuide(
        NoteTextCache(store)
    )

    private val instructions = RelativePath("Notekea/Notekea.md")
    private val atRoot = RelativePath("Notekea.md")
    private val recipe = RelativePath("Notekea/Skills/Recipe card.md")
    private val summary = RelativePath("Notekea/Skills/Document summary.md")
    private val empty = RelativePath("Notekea/Skills/Empty.md")
    private val notes = listOf(instructions, recipe, summary, empty).map { entry(it.value) }

    @Test
    fun `the chat's memory is read from the Notekea folder, and is empty when the vault has none`() = runTest {
        val memory = RelativePath("Notekea/Memory.md")
        store.texts[memory] = "## Areas\n- \"work\" is `Trabajo/`"

        val read = guide.memoryOf(
            VAULT,
            notes + entry(memory.value)
        )

        assertEquals(
            listOf(listOf("\"work\" is `Trabajo/`"), emptyList()),
            listOf(
                read.map { it.text },
                guide.memoryOf(VAULT, notes)
            )
        )
    }

    @Test
    fun `the vault's instructions are its note's text, and none when it has no such note or it is empty`() = runTest {
        store.texts[instructions] = "New notes go in Inbox. Write in Spanish."
        val read = guide.instructionsOf(VAULT, notes)

        val missing = guide.instructionsOf(
            VAULT,
            notes.drop(1)
        )

        store.texts[instructions] = "  \n"

        val blank = VaultGuide(NoteTextCache(store)).instructionsOf(VAULT, notes)

        assertEquals(
            listOf("New notes go in Inbox. Write in Spanish.", null, null),
            listOf(read, missing, blank)
        )
    }

    @Test
    fun `the vault's instructions are read from the Notekea folder, not from a note of that name at the root`() =
        runTest {
            store.texts[atRoot] = "Write in English."

            val read = guide.instructionsOf(
                VAULT,
                notes.drop(n = 1) + entry(atRoot.value)
            )

            assertEquals(null, read)
        }

    @Test
    fun `the person's skills are the notes of the folder, beside the app's, and one of the same name replaces it`() =
        runTest {
            store.texts[recipe] = "# Write a recipe as a card\nIngredients first, as a list.\nThen the steps."
            store.texts[summary] = "Summaries my way\nThree bullets, no more."
            store.texts[empty] = ""

            val skills = guide.skillsOf(VAULT, notes)

            assertEquals(
                listOf(
                    listOf(
                        "comparison table",
                        "study cards",
                        "flowchart",
                        "grouped chart",
                        "meeting notes",
                        "document summary",
                        "recipe card"
                    ),
                    Skill(
                        "recipe card",
                        "Write a recipe as a card",
                        "Ingredients first, as a list.\nThen the steps."
                    ),
                    "Three bullets, no more."
                ),
                listOf(
                    skills.map { it.name },
                    skills.last(),
                    skills.first { it.name == "document summary" }.instructions
                )
            )
        }

    // The review of 2026-12-28: past 2,000 characters the instructions were cut, and no one was told.
    @Test
    fun `the instructions and skills a turn is not given whole are named, and are the same in any order`() = runTest {
        val many = (10..23).map { RelativePath("Notekea/Skills/S$it.md") }
        many.forEach { store.texts[it] = "What it does\nShort." }
        store.texts[many.first()] = "What it does\n" + "Long. ".repeat(300)
        store.texts[instructions] = "Write in Spanish. ".repeat(200)
        val all = (many + instructions).map { entry(it.value) }

        assertEquals(
            List(2) { setOf("Notekea/Skills/S10", "Notekea/Notekea", "Notekea/Skills/S22", "Notekea/Skills/S23") },
            listOf(all, all.reversed()).map { guide.cutIn(VAULT, it).toSet() }
        )

        assertEquals(emptyList(), guide.cutIn(VAULT, all.subList(1, 5)))
    }

    // The code review of 2026-12-07: a vault's own study cards lost the tool the app's skill owns, and make_cards was
    // offered to every writing turn again.
    @Test
    fun `a vault's skill that replaces one of the app's keeps its work and tools`() = runTest {
        val cards = RelativePath("Notekea/Skills/Study cards.md")
        store.texts[cards] = "Cards my way\nOne fact a card."

        val skill = guide
            .skillsOf(vaultPath = VAULT, notes = listOf(entry(cards.value)))
            .first { it.name == "study cards" }

        assertEquals(
            listOf<Any?>("Cards my way", WorkKind.WRITE, setOf("make_cards")),
            listOf(skill.description, skill.work, skill.tools)
        )
    }

    // The tools a chart's turn is not given, and what it may append, were lost with the app's skill.
    @Test
    fun `a vault's skill that replaces one of the app's keeps its limits`() = runTest {
        val chart = RelativePath("Notekea/Skills/Flowchart.md")
        store.texts[chart] = "Charts my way\nFew steps."

        val skill = guide
            .skillsOf(vaultPath = VAULT, notes = listOf(entry(chart.value)))
            .first { it.name == "flowchart" }

        assertEquals(
            BuiltInSkills.all
                .first { it.name == "flowchart" }
                .copy(description = "Charts my way", instructions = "Few steps."),
            skill
        )
    }
}
