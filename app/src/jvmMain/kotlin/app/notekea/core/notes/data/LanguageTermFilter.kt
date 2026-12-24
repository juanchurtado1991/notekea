package app.notekea.core.notes.data

import org.apache.lucene.analysis.TokenFilter
import org.apache.lucene.analysis.TokenStream
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute

/** Each of [words] with the code of the language that read it, as the index holds it ([termOf]). */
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
        // In no word of any language.
        private const val SEPARATOR = '\u001f'

        /**
         * [word] as the language of [code] reads it, apart from the same letters in another: "gener" is what English
         * makes of "general" and Spanish of "género".
         */
        fun termOf(code: String, word: String): String = "$code$SEPARATOR$word".substringAfter(SEPARATOR)
    }
}
