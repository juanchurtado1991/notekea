package app.notekea.chat.domain.context

import kotlin.test.Test
import kotlin.test.assertEquals

/** A file's text as a request carries it: whole up to what one turn takes, its words counted in all of it. */
class AttachedFileTest {
    @Test
    fun aShortFileGoesWhole() {
        val file = AttachedFile.of("Clase.txt", "  La luz da energía.  ")
        val shape = listOf(file.text, file.words, file.isCut)
        val expected = listOf("La luz da energía.", 4, false)
        assertEquals(expected, shape)
    }

    @Test
    fun aLongFileGoesCutAndSaysSo() {
        val read = "palabra ".repeat(3_000)
        val file = AttachedFile.of("Libro.txt", read)
        val shape = listOf(file.text.length, file.words, file.isCut)
        val expected = listOf(AttachedFile.MOST_CHARS, 3_000, true)
        assertEquals(expected, shape)
    }

    @Test
    fun aRequestCarriesTheTextUnderIt() {
        val file = AttachedFile.of("Clase.txt", "Texto")
        val asked = file.requestOf("Resume")
        assertEquals("Resume\n\nTexto", asked)
    }
}
