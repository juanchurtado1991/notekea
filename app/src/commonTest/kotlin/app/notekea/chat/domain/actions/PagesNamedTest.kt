package app.notekea.chat.domain.actions

import app.notekea.chat.domain.writing.ReadPage
import kotlin.test.Test
import kotlin.test.assertEquals

/** The web pages a new note is written from, as the model names them. */
class PagesNamedTest {
    private val page = ReadPage("https://example.org/fig-trees-of-spain", "Fig trees of Spain\nPrune in winter.")

    @Test
    fun `a page named by its title and by its address is one source`() {
        val step = PlannedStep(
            ActionKind.WRITE_FROM_NOTES,
            mapOf(ActionField.TITLE to "Pruning"),
            listOf("Fig trees of Spain", page.address)
        )

        val targets = VaultNames(emptyList(), null, listOf(page)).targetsOf(step)

        assertEquals(listOf(page), targets.valueOrNull()?.pages)
    }
}
