package app.notekea.core.notes.domain

import app.notekea.core.domain.files.ValidateFileNameUseCase
import kotlin.test.Test
import kotlin.test.assertEquals

/** The one rule a chart's name meets, in the Charts tab and in a note's More › Chart alike. */
class ChartNameTest {
    private val charts = listOf(RelativePath(value = "Shop/Orders.canvas"))

    private fun refusalOf(name: String) = ChartName.refusal(
        name = name,
        charts = charts,
        validateFileName = ValidateFileNameUseCase()
    )

    @Test
    fun `a name no file may have, or a chart's of any folder and case, is refused`() {
        assertEquals(
            expected = listOf(
                NotesError.InvalidName,
                NotesError.InvalidName,
                NotesError.NameTaken(name = "orders"),
                null
            ),
            actual = listOf("", "a/b", "orders", "Stock").map { refusalOf(name = it) }
        )
    }
}
