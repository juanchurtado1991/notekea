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

    @Test
    fun `an accent apart from its letter folds with it, but where positions must match it stays`() {
        val apart = "Cafe\u0301s y Te\u0301"

        assertEquals(
            listOf<Any?>("cafes y te", listOf("cafes", "y", "te"), " cafes y te ", "caf\u00E9syt\u00E9", apart.length),
            listOf(
                TextFolder.fold(apart),
                TextFolder.words(apart),
                TextFolder.spaced(apart),
                TextFolder.lettersAndDigits(apart),
                TextFolder.foldInPlace(apart).length
            )
        )
    }

    // The accented letters were a list: "bucuresti" did not find "București", nor "αθηνα" "Αθήνα".
    @Test
    fun `the accents of every Latin, Greek and Cyrillic letter fold in place`() {
        assertEquals(
            listOf("ceska", "lodz", "tieng viet", "bucuresti", "dorde", "istanbul", "αθηνα", "елка"),
            listOf("Česká", "Łódź", "Tiếng Việt", "București", "Đorđe", "İstanbul", "Αθήνα", "Ёлка")
                .map { TextFolder.foldInPlace(it) }
        )
    }

    @Test
    fun `a word in Hindi or Thai keeps its marks`() {
        assertEquals(
            listOf("हिन्दी", "ที่นี่"),
            TextFolder.words("हिन्दी, ที่นี่.")
        )
    }

    // "⚠️ Avisos" was three words, the first of them the mark that draws the emoji in color: no request said it.
    @Test
    fun `a mark alone is no word, and an accent over another folds too`() {
        assertEquals(
            listOf(listOf("avisos"), listOf("1", "plan"), listOf("ojo"), emptyList()),
            listOf("\u26A0\uFE0F Avisos", "1\uFE0F\u20E3 Plan", "\u1ECDj\u1ECD\u0301", "\u2764\uFE0F")
                .map { TextFolder.words(it) }
        )
    }
}
