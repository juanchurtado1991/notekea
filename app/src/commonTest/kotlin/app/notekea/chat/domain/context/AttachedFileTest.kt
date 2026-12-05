package app.notekea.chat.domain.context

import kotlin.test.Test
import kotlin.test.assertEquals

/** A file's text as a request carries it: whole up to what one turn takes, its words counted in all of it. */
class AttachedFileTest {
    @Test
    fun aShortFileGoesWhole() {
        val file = AttachedFile.of(name = "Clase.txt", read = "  La luz da energía.  ")
        val shape = listOf(file.text, file.words, file.isCut)
        val expected = listOf("La luz da energía.", 4, false)
        assertEquals(expected = expected, actual = shape)
    }

    @Test
    fun aLongFileGoesCutAndSaysSo() {
        val read = "palabra ".repeat(n = 3_000)
        val file = AttachedFile.of(name = "Libro.txt", read = read)
        val shape = listOf(file.text.length, file.words, file.isCut)
        val expected = listOf(AttachedFile.MOST_CHARS, 3_000, true)
        assertEquals(expected = expected, actual = shape)
    }

    @Test
    fun aRequestCarriesTheTextUnderIt() {
        val file = AttachedFile.of(name = "Clase.txt", read = "Texto")
        val asked = file.requestOf(request = "Resume")
        assertEquals(expected = "Resume\n\nTexto", actual = asked)
    }
}
