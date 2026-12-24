package app.notekea.suggestions.domain

import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.suggestions.domain.SuggestionFixtures.lookOf
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the code finds in the notes, each kind sure of itself, and silent where it could guess wrong. */
class FindSuggestionsUseCaseTest {
    private val find = FindSuggestionsUseCase(
        JetBrainsMarkdownLinkFinder(),
        JetBrainsMarkdownMentionFinder()
    )

    private fun idsOf(
        texts: Map<String, String>,
        kind: SuggestionKind,
        attachments: List<String> = emptyList()
    ) = find(
        look = lookOf(texts, attachments),
        kinds = setOf(kind)
    ).map { it.id }

    @Test
    fun `open tasks of last week's daily notes are left behind, not today's, a done one or an older note's`() {
        val texts = mapOf(
            "journal/2026-12-03.md" to "- [ ] Call the plumber\n- [x] Pay rent\n",
            "journal/2026-12-01.md" to "- [x] Done already\n",
            "journal/2026-12-05.md" to "- [ ] Today's own\n",
            "journal/2026-11-20.md" to "- [ ] Too old\n",
            "Projects/Plan.md" to "- [ ] Not a daily note\n"
        )

        assertEquals(
            listOf("tasks|journal/2026-12-03.md"),
            idsOf(texts, SuggestionKind.TASKS_LEFT)
        )
    }

    @Test
    fun `a date within a month is coming, a past one, a far one, an unclear day and month, a task's or code's are not`() {
        val texts = mapOf(
            "Home/Contract.md" to "Ends 2026-12-20.\nSigned 2025-01-10.\nRenew by 2027-06-01.",
            "Home/Visit.md" to "Dentist on 28/12/2026, and maybe 05/12/2026.",
            "Home/Tasks.md" to "- [ ] Pay before 2026-12-10",
            "Home/Code.md" to "```\nexpires = 2026-12-11\n```",
            "journal/2026-12-04.md" to "Meeting on 2026-12-15"
        )

        assertEquals(
            listOf("date|Home/Contract.md|2026-12-20", "date|Home/Visit.md|2026-12-28"),
            idsOf(texts, SuggestionKind.DATES_COMING).sorted()
        )
    }

    @Test
    fun `a link to a missing note is broken, one to a heading, a file, a day or a note that exists is not`() {
        val texts = mapOf(
            "Recipes/Arepas.md" to "With [[Hogao]], [[#Dough]], ![[photo.png]], [[2026-12-24]].",
            "Recipes/Guiso.md" to "Like [[Arepas]] and [[Hogao|the sauce]] again.",
            "templates/Daily.md" to "[[Template only]]"
        )

        assertEquals(
            listOf("link|Recipes/Arepas.md|hogao", "link|Recipes/Guiso.md|hogao"),
            idsOf(texts, SuggestionKind.BROKEN_LINKS)
        )
    }

    @Test
    fun `a note named as another, with nine in ten of its lines, is a copy, one only named alike is not`() {
        val lines = (1..10).joinToString("\n") { "Step $it of the arepas, kneaded slowly" }

        val texts = mapOf(
            "Recipes/Arepas.md" to lines,
            "Recipes/Arepas (Copy 1).md" to lines,
            "Recipes/Arepas con queso.md" to "Cheese, butter and a griddle: another recipe.",
            "Trips/Cafe\u0301.md" to lines,
            "Trips/Caf\u00E9 (Copy 1).md" to lines
        )

        assertEquals(
            listOf(
                "copy|Recipes/Arepas.md|Recipes/Arepas (Copy 1).md",
                "copy|Trips/Cafe\u0301.md|Trips/Caf\u00E9 (Copy 1).md"
            ),
            idsOf(texts, SuggestionKind.DUPLICATES)
        )
    }

    @Test
    fun `a kind turned off is not looked for`() {
        val texts = mapOf("Recipes/Arepas.md" to "Serve with [[Hogao]]")
        val found = find(lookOf(texts), setOf(SuggestionKind.DUPLICATES))
        assertEquals(emptyList(), found)
    }

    // The suggestions' review: a name two notes share was called broken.
    @Test
    fun `a link to a name two notes share is not broken`() {
        val texts = mapOf(
            "Work/Ideas.md" to "Work ideas",
            "Home/Ideas.md" to "Home ideas",
            "Plans.md" to "See [[Ideas]]"
        )

        assertEquals(
            emptyList(),
            idsOf(texts, SuggestionKind.BROKEN_LINKS)
        )
    }

    // The suggestions' review: a template's date of today, and dates in code, links and addresses, were coming.
    @Test
    fun `today's date, and one in inline code, a link or an address, is not coming`() {
        val text = "Made 2026-12-05. `2026-12-09` [[2026-12-10]] [x](n/2026-12-11.md) " +
            "https://a.b/2026-12-12"

        val texts = mapOf("Home/Note.md" to text)

        assertEquals(
            emptyList(),
            idsOf(texts, SuggestionKind.DATES_COMING)
        )
    }

    @Test
    fun `a name of two words, or one written with its capital, is a mention, a common word or a linked note is not`() {
        val texts = mapOf(
            "People/Tía Rosa.md" to "My aunt",
            "Food/Hogao.md" to "A sauce",
            "Plans/Plan.md" to "The plan",
            "Food/Arepas.md" to "Serve with Hogao, ask tía rosa; the plan is [[Hogao]] later.",
            "Food/Guiso.md" to "Hogao again. With Hogao, and the hogao sauce, a plan for Tía Rosa."
        )

        val found = find(look = lookOf(texts), kinds = setOf(SuggestionKind.MENTIONS))
            .map { suggestion ->
                (suggestion as Suggestion.Mentions).let {
                    "${it.path.value}: ${it.targets.map { t ->
                        t.nameWithoutExtension
                    }}"
                }
            }

        assertEquals(
            listOf("Food/Arepas.md: [Tía Rosa]", "Food/Guiso.md: [Hogao, Tía Rosa]"),
            found
        )
    }

    @Test
    fun `a name is a mention, and two notes of one name are named by none, however their accents are written`() {
        val texts = mapOf(
            "People/T\u00EDa Rosa.md" to "My aunt",
            "Food/Cafe\u0301.md" to "Strong",
            "Food/Guiso.md" to "Ask ti\u0301a rosa for a Caf\u00E9.",
            "Food/Lim\u00E3o.md" to "Sour",
            "Notes/Lima\u0303o.md" to "Sour too",
            "Food/Sopa.md" to "With Lim\u00E3o."
        )

        val named = find(look = lookOf(texts), kinds = setOf(SuggestionKind.MENTIONS))
            .map { it as Suggestion.Mentions }
            .map { it.path.value to it.targets.map { target -> target.value }.toSet() }

        assertEquals(
            listOf("Food/Guiso.md" to setOf("People/T\u00EDa Rosa.md", "Food/Cafe\u0301.md")),
            named
        )
    }

    // Only the English "'s" was taken off a word: a name after a French article or before a Turkish ending was missed.
    @Test
    fun `a name is a mention whatever an apostrophe joins to it, and one inside another name is not`() {
        val texts = mapOf(
            "Food/Hogao.md" to "A sauce",
            "Places/Ankara.md" to "A city",
            "People/María.md" to "A friend",
            "Notes/Français.md" to "Avec l'Hogao et l’Hogao.",
            "Notes/Türkçe.md" to "Dün Ankara'da kaldık.",
            "Notes/English.md" to "We like Hogao's smell.",
            "Notes/Other.md" to "Ask Ana-María."
        )

        val named = find(look = lookOf(texts), kinds = setOf(SuggestionKind.MENTIONS))
            .map { it as Suggestion.Mentions }
            .associate { it.path.nameWithoutExtension to it.targets.map { target -> target.nameWithoutExtension } }

        assertEquals(
            mapOf("Français" to listOf("Hogao"), "Türkçe" to listOf("Ankara"), "English" to listOf("Hogao")),
            named
        )
    }

    // Names were looked for up to five words long.
    @Test
    fun `a name is a mention however many words it has`() {
        val texts = mapOf(
            "Places/La casa de mi abuela Rosa.md" to "A house",
            "Notes/Viaje.md" to "Fuimos a la casa de mi abuela Rosa ayer."
        )

        assertEquals(
            listOf(listOf("La casa de mi abuela Rosa")),
            find(look = lookOf(texts), kinds = setOf(SuggestionKind.MENTIONS))
                .map { found -> (found as Suggestion.Mentions).targets.map { it.nameWithoutExtension } }
        )
    }

    // The seventh review of 2026-12-20: a line's opening marks were LineMarks' one mark, so a name after `**` or
    // `- **` was taken for one written with its capital mid-sentence; digits alone are a word (`12345 Rent`).
    @Test
    fun `a name after a line's marks only has its capital from the line, after digits from itself`() {
        val texts = mapOf(
            "Money/Rent.md" to "What we pay",
            "Home/Budget.md" to "**Rent** is due\n- **Rent**: 870\n1. *Rent* soon\n- - Rent\n#######  Rent\n" +
                "- [x] Rent\n| Rent | 870 |\n> [!note] Rent",
            "Home/Codes.md" to "12345 Rent"
        )

        val found = find(look = lookOf(texts), kinds = setOf(SuggestionKind.MENTIONS))
            .map { (it as Suggestion.Mentions).path.value }

        assertEquals(listOf("Home/Codes.md"), found)
    }

    @Test
    fun `a note with no cards in a folder studied with cards is told, a short one or one elsewhere is not`() {
        val long = "Facts to study. ".repeat(30)

        val texts = mapOf(
            "Biology/Cells.md" to "#flashcards\nCell::unit",
            "Biology/Genes.md" to "#flashcards\nGene::unit",
            "Biology/Proteins.md" to long,
            "Biology/Todo.md" to "short",
            "History/Rome.md" to long
        )

        assertEquals(
            listOf("cards|Biology/Proteins.md"),
            idsOf(texts, SuggestionKind.CARDS)
        )
    }
}
