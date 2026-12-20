package app.notekea.core.notes.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class TextFolderTest {
    @Test
    fun `a text folds one character for one, lowercase and without accents`() {
        assertEquals(
            expected = "cafe con nino",
            actual = TextFolder.fold(text = "Café con Niño")
        )
    }

    @Test
    fun `a text's words are its folded runs of letters and digits, of the length asked`() {
        val text = "Reunión con Ana: Q3-2026, el día 12 (sí)."

        assertEquals(
            expected = listOf("reunion", "con", "ana", "q3", "2026", "el", "dia", "12", "si"),
            actual = TextFolder.words(text = text)
        )

        assertEquals(
            expected = listOf("reunion", "2026"),
            actual = TextFolder.words(text = text, minLength = 4)
        )
    }

    @Test
    fun `without digits a word is its letters alone`() {
        assertEquals(
            expected = listOf("dec", "reunion", "q"),
            actual = TextFolder.words(text = "dec2024 Reunión Q3", withDigits = false)
        )
    }
}
