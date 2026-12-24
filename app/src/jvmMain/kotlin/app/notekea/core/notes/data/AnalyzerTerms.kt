package app.notekea.core.notes.data

import org.apache.lucene.analysis.Analyzer
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute

/** The words of [text] as this analyzer reads them, in order. */
internal fun Analyzer.termsOf(text: String): List<String> {
    val terms = mutableListOf<String>()

    tokenStream("", text).use { stream ->
        val term = stream.addAttribute(CharTermAttribute::class.java)
        stream.reset()
        while (stream.incrementToken()) terms += term.toString()
        stream.end()
    }

    return terms
}
