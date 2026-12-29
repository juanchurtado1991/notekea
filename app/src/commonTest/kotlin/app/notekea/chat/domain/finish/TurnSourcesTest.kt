package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * An answer of the loop is shown with the sources of the notes it names: a passage its search gave, or the note it read
 * whole.
 */
class TurnSourcesTest {
    private val arepas = RelativePath("Recipes/Arepas.md")
    private val soup = RelativePath("Recipes/Soup.md")
    private val lease = RelativePath("Home/Lease.md")

    private val passage = AnswerSource(
        1,
        arepas,
        listOf("Arepas", "Dough"),
        10..40,
        "2½ cups of warm water"
    )

    @Test
    fun `only the notes the answer names are its sources, numbered as it names them, a whole note opening as one`() {
        val sources = TurnSources.of(
            "The Soup note serves 4; Arepas take 2½ cups of water.",
            listOf(passage),
            listOf(arepas, soup, lease)
        )

        assertEquals(
            listOf(
                Triple(1, soup, IntRange.EMPTY),
                Triple(2, arepas, 10..40)
            ),
            sources.map { Triple(it.number, it.note, it.range) }
        )
    }

    @Test
    fun `an answer that names no note is from the one it was asked about, when it was read`() {
        val read = listOf(arepas, lease)

        fun sourcesOf(answer: String, meant: RelativePath?) =
            TurnSources.of(answer, listOf(passage), read, meant = meant).map { it.note }

        assertEquals(
            listOf(listOf(lease), listOf(arepas), emptyList(), emptyList()),
            listOf(
                sourcesOf("Me parece un buen contrato.", lease),
                sourcesOf("Arepas は良さそうです。", lease),
                sourcesOf("Es gefällt mir.", soup),
                sourcesOf("Es gefällt mir.", null)
            )
        )
    }

    @Test
    fun `a note is named only by its whole name, never inside another word`() {
        val art = RelativePath("Notes/Art.md")

        assertEquals(
            emptyList(),
            TurnSources.of(
                "Start the dough at once.",
                emptyList(),
                listOf(art)
            )
        )
    }

    @Test
    fun `a note named with its accents apart is a source of the answer that writes them joined`() {
        val cafe = RelativePath("Food/Cafe\u0301.md")

        assertEquals(
            listOf(cafe),
            TurnSources.of("The caf\u00E9 note says two spoons.", emptyList(), listOf(cafe)).map { it.note }
        )
    }

    @Test
    fun `only the tables with a row the answer names show under it`() {
        val named = FoundNotes(rows = listOf(FoundRow(soup)))

        val corrected = FoundNotes(
            rows = listOf(
                FoundRow(lease, listOf("rated 4"))
            )
        )

        assertEquals(
            listOf(named),
            TurnSources.tablesOf(
                "The Soup note serves 4.",
                listOf(corrected, named, named)
            )
        )
    }

    @Test
    fun `the not found reply has no sources`() {
        assertEquals(
            emptyList(),
            TurnSources.of("", listOf(passage), listOf(arepas))
        )
    }

    // Suite 28 (2026-12-15): "what's still open for the lisbon trip?" listed the vault's 18 open tasks, twice over.
    @Test
    fun `asked of one note, a list of tasks shows that note's alone, unless the answer tells of another's`() {
        val own = FoundRow(soup, listOf("Buy the leeks"))
        val other = FoundRow(lease, listOf("Sign the lease"))

        val week = FoundNotes(
            rows = listOf(other, own),
            isTasks = true
        )

        val leeks = "Buy the leeks, for the Soup."

        val shown = listOf(
            soup to leeks,
            arepas to leeks,
            null to leeks,
            // The review of 2026-12-15: "what else is open, besides the soup?".
            soup to "Besides the Soup: sign the lease."
        ).map { (meant, answer) ->
            TurnSources
                .tablesOf(
                    answer = answer,
                    tables = listOf(week, week.copy(query = "year")),
                    meant = meant
                ).map { it.rows }
        }

        val all = listOf(other, own)

        assertEquals(
            listOf(listOf(listOf(own)), listOf(all), listOf(all, all), listOf(all)),
            shown
        )
    }
}
