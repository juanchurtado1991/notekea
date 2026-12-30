package app.notekea.core.notes.data

import org.apache.lucene.analysis.Analyzer
import org.apache.lucene.analysis.CharArraySet
import org.apache.lucene.analysis.TokenStream

internal class NoteLanguage(
    val code: String,
    val commonWords: CharArraySet,
    analyzerWithout: (CharArraySet) -> Analyzer
) {
    private val analyzer = UnaccentedAnalyzer(analyzerWithout(CharArraySet.EMPTY_SET))

    fun streamOf(field: String, text: String): TokenStream = LanguageTermFilter(analyzer.tokenStream(field, text), code)

    fun indexedTermsOf(word: String): List<String> = termsOf(word).map { LanguageTermFilter.termOf(code, it) }

    fun termsOf(text: String): List<String> = analyzer.termsOf(text)
}
