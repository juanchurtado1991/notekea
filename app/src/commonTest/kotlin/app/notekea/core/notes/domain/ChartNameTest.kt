package app.notekea.core.notes.domain

import app.notekea.core.domain.files.ValidateFileNameUseCase
import kotlin.test.Test
import kotlin.test.assertEquals

/** The one rule a chart's name meets, in the Charts tab and in a note's More › Chart alike. */
class ChartNameTest {
    private val charts = listOf(RelativePath("Shop/Orders.canvas"))

    private fun refusalOf(name: String) = ChartName.refusal(
        name,
        charts,
        ValidateFileNameUseCase()
    )

    @Test
    fun `a name no file may have, or a chart's of any folder and case, is refused`() {
        assertEquals(
            listOf(
                NotesError.InvalidName,
                NotesError.InvalidName,
                NotesError.NameTaken("orders"),
                null
            ),
            listOf("", "a/b", "orders", "Stock").map { refusalOf(it) }
        )
    }

    @Test
    fun `a chart's name with its accents written otherwise is the same name`() {
        val held = listOf(RelativePath("Shop/Caf\u00E9.canvas"))

        assertEquals(
            NotesError.NameTaken("Cafe\u0301"),
            ChartName.refusal("Cafe\u0301", held, ValidateFileNameUseCase())
        )
    }
}
