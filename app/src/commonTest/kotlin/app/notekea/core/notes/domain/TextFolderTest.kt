package app.notekea.core.notes.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class TextFolderTest {
    @Test
    fun `a text folds one character for one, lowercase and without accents`() {
        assertEquals(
            "cafe con nino",
            TextFolder.fold("Café con Niño")
        )
    }

    @Test
    fun `a text's words are its folded runs of letters and digits, of the length asked`() {
        val text = "Reunión con Ana: Q3-2026, el día 12 (sí)."

        assertEquals(
            listOf("reunion", "con", "ana", "q3", "2026", "el", "dia", "12", "si"),
            TextFolder.words(text)
        )

        assertEquals(
            listOf("reunion", "2026"),
            TextFolder.words(text, 4)
        )
    }

    @Test
    fun `without digits a word is its letters alone`() {
        assertEquals(
            listOf("dec", "reunion", "q"),
            TextFolder.words("dec2024 Reunión Q3", withDigits = false)
        )
    }
}
