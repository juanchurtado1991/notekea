package app.notekea.core.notes.data

import org.apache.lucene.analysis.Analyzer
import org.apache.lucene.analysis.LowerCaseFilter
import org.apache.lucene.analysis.snowball.SnowballFilter
import org.apache.lucene.analysis.standard.StandardTokenizer

/** Words without their endings, as Snowball takes them off in [language] ("Spanish"). */
internal class SnowballAnalyzer(private val language: String) : Analyzer() {
    override fun createComponents(fieldName: String): TokenStreamComponents {
        val tokenizer = StandardTokenizer()
        return TokenStreamComponents(tokenizer, SnowballFilter(LowerCaseFilter(tokenizer), language))
    }
}
