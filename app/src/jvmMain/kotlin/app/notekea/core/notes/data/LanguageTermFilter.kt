package app.notekea.core.notes.data

import org.apache.lucene.analysis.TokenFilter
import org.apache.lucene.analysis.TokenStream
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute

internal class LanguageTermFilter(words: TokenStream, private val code: String) : TokenFilter(words) {
    private val term = addAttribute(CharTermAttribute::class.java)

    override fun incrementToken(): Boolean {
        val hasWord = input.incrementToken()

        if (hasWord) {
            val marked = termOf(code, term.toString())
            term.setEmpty().append(marked)
        }

        return hasWord
    }

    companion object {
        private const val SEPARATOR = '\u001f'

        /** Words are marked with their language: "gener" is English "general" and Spanish "género". */
        fun termOf(code: String, word: String): String = "$code$SEPARATOR$word"
    }
}
