package app.notekea.core.notes.data

import org.apache.lucene.analysis.Analyzer
import org.apache.lucene.analysis.AnalyzerWrapper
import org.apache.lucene.analysis.miscellaneous.ASCIIFoldingFilter

/** What [language] reads, with the accents taken off after it: its endings are told by them. */
internal class UnaccentedAnalyzer(private val language: Analyzer) : AnalyzerWrapper(language.reuseStrategy) {
    override fun getWrappedAnalyzer(fieldName: String): Analyzer = language

    override fun wrapComponents(fieldName: String, components: TokenStreamComponents): TokenStreamComponents =
        TokenStreamComponents(components.getSource(), ASCIIFoldingFilter(components.tokenStream))
}
