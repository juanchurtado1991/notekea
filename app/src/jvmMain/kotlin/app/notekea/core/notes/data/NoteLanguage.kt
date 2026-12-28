package app.notekea.core.notes.data

import org.apache.lucene.analysis.Analyzer
import org.apache.lucene.analysis.CharArraySet
import org.apache.lucene.analysis.TokenStream

/**
 * One language as Lucene knows it: its [code], the words any text in it holds ("the", "de") and how it reads them,
 * without its endings nor accents: "recetas" and "receta" are one word, "canción" and "cancion".
 */
internal class NoteLanguage(
    val code: String,
    val commonWords: CharArraySet,
    analyzerWithout: (CharArraySet) -> Analyzer
) {
    // No word is dropped: a question of common words alone still finds the note that says them.
    private val analyzer = UnaccentedAnalyzer(analyzerWithout(CharArraySet.EMPTY_SET))

    /** The words of [text] for [field], each marked as this language's, to be read once and at once. */
    fun streamOf(field: String, text: String): TokenStream = LanguageTermFilter(analyzer.tokenStream(field, text), code)

    /**
     * [word] as [streamOf] gives it to the index: none when it is no word here, and several when the language parts it,
     * as Persian does at the invisible mark that joins two words into one.
     */
    fun indexedTermsOf(word: String): List<String> = termsOf(word).take(1).map { LanguageTermFilter.termOf(code, it) }

    /** The words of [text] as this language reads them. */
    fun termsOf(text: String): List<String> = analyzer.termsOf(text)
}
