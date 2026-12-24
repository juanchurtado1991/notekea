package app.notekea.core.notes.data

import org.apache.lucene.analysis.Analyzer
import org.apache.lucene.analysis.AnalyzerWrapper
import org.apache.lucene.analysis.miscellaneous.ASCIIFoldingFilter
import org.apache.lucene.analysis.standard.StandardAnalyzer
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute
import java.util.Locale

/**
 * How the search index reads the words of notes and questions: split as Unicode words, lower case, without accents
 * ("canción" and "cancion" are one word), and without the endings of the note's own language: "recetas" and "receta"
 * are one word, and "Häuser" and "Haus". Each language has its field ([fieldOf]), and a question is read as each field
 * reads its notes.
 */
internal class NoteAnalyzer(
    private val computerLanguage: String = Locale.getDefault().language
) : AnalyzerWrapper(Analyzer.PER_FIELD_REUSE_STRATEGY) {
    private val plain = StandardAnalyzer()

    /**
     * The field [text] is indexed in, by the language whose common words it holds most of. A text with none, or with as
     * many of several, is taken to be in the computer's language when it can be; in a language Lucene does not know,
     * its words are kept whole.
     */
    fun fieldOf(text: String): String {
        val words = wordsOf(text)
        val said = NoteLanguages.all.associate { language ->
            language.code to words.count { language.commonWords.contains(it) }
        }
        val most = said.values.max()
        val likely = said.filterValues { it == most }.keys

        return when {
            computerLanguage in likely -> FIELD + computerLanguage
            most == 0 -> FIELD
            else -> FIELD + likely.first()
        }
    }

    /** Whether [field] is one [fieldOf] gives. */
    fun isWords(field: String): Boolean = field.startsWith(FIELD)

    /** The words of [text], lower case, as they are written. */
    fun wordsOf(text: String): List<String> = termsOf(plain, FIELD, text)

    /** [word] as [field] holds it; null when it holds none. */
    fun termOf(field: String, word: String): String? = termsOf(this, field, word).firstOrNull()

    private fun termsOf(analyzer: Analyzer, field: String, text: String): List<String> {
        val terms = mutableListOf<String>()

        analyzer.tokenStream(field, text).use { stream ->
            val term = stream.addAttribute(CharTermAttribute::class.java)
            stream.reset()
            while (stream.incrementToken()) terms += term.toString()
            stream.end()
        }

        return terms
    }

    override fun getWrappedAnalyzer(fieldName: String): Analyzer {
        val code = fieldName.removePrefix(FIELD)
        return NoteLanguages.all.firstOrNull { it.code == code }?.analyzer ?: plain
    }

    override fun wrapComponents(fieldName: String, components: TokenStreamComponents): TokenStreamComponents =
        TokenStreamComponents(components.getSource(), ASCIIFoldingFilter(components.tokenStream))

    private companion object {
        // Not "text", the field of the indexes made before, whose words are cut as Spanish ones.
        const val FIELD = "words."
    }
}
