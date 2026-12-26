package app.notekea.core.notes.data

import app.notekea.core.notes.domain.WordForms
import app.notekea.core.notes.domain.WordReader
import org.apache.lucene.analysis.Analyzer
import java.util.Locale

/**
 * The words of a language as Lucene reads them in both its ways, [NoteLanguage]'s and Snowball's: the first leaves
 * "casa" and "casas" apart, the second "Auto" and "Autos".
 */
internal class LuceneWordForms(private val languages: NoteLanguages = NoteLanguages()) : WordForms {
    override fun readerOf(texts: List<String>): WordReader {
        val ways = texts
            .map { text -> languages.of(text) { emptyList() } }
            .distinct()
            .flatMap(::waysOf)

        return WordReader { word ->
            // One cut in several is no word of that language: a run of Japanese, which has no endings to take off.
            ways
                .mapIndexedNotNull { index, termsOf -> termsOf(word).singleOrNull()?.let { "$index $it" } }
                .toSet()
        }
    }

    private fun waysOf(language: NoteLanguage): List<(String) -> List<String>> {
        val snowball = snowballOf(language.code) ?: return listOf(language::termsOf)
        return listOf(language::termsOf, { word -> snowball.termsOf(word) })
    }

    // Snowball knows a language by its English name; null for one it does not have.
    private fun snowballOf(code: String): Analyzer? {
        val name = Locale
            .forLanguageTag(code)
            .getDisplayLanguage(Locale.ENGLISH)
            .substringBefore(' ')

        val analyzer = UnaccentedAnalyzer(SnowballAnalyzer(name))

        return try {
            analyzer.termsOf(name)
            analyzer
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
