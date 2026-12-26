package app.notekea.chat.domain.tools.lookup

import app.notekea.core.domain.WholeWord
import app.notekea.core.notes.data.LuceneWordForms
import app.notekea.core.notes.data.NoteLanguages
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.measureTime

class SearchTimeTest {
    @Test
    fun `the time of one search over thousands of notes`() {
        val random = Random(7)
        val letters = "aeioubcdlmnrst"
        val rare = List(60_000) { (0..random.nextInt(3, 10)).map { letters.random(random) }.joinToString("") }
        val common = "el la los las de que y en un una por con para se no es su al lo como más pero sus le ya o fue".split(" ")
        val texts = (0 until 5_000).associate { note ->
            RelativePath("n$note.md") to (0 until 500).joinToString(" ") {
                if (it % 2 == 0) common.random(random) else rare.random(random)
            } + if (note % 100 == 0) " casas" else if (note % 100 == 1) " casa" else ""
        }
        val said = (1..4).map {
            val old = measureTime {
                val form = Regex("${WholeWord.START}(?:casa)(?:s|es)?${WholeWord.END}")
                texts.mapValues { (_, text) -> TextFolder.fold(text) }.filterValues { form.containsMatchIn(it) }
            }
            val exact = measureTime { texts.filterValues { "casa" in TextFolder.fold(it) && TextFolder.missingIn(it, "casa").isEmpty() } }
            val near = measureTime {
                val reader = LuceneWordForms(NoteLanguages("es")).readerOf(
                    listOf("etiqueta las notas que hablan de la casa", "the house is on the hill", "das Haus ist alt")
                )
                NearWords(listOf("casa"), reader).of(texts)
            }
            val split = measureTime { texts.values.sumOf { TextFolder.writtenWords(it).size }
            }
            val languages = measureTime { texts.values.forEach { NoteLanguages("es").of(it) { emptyList() } } }
            "old $old, exact $exact, near $near (split alone $split), language of every note $languages"
        }
        assertEquals("", said.joinToString(" | "))
    }
}
