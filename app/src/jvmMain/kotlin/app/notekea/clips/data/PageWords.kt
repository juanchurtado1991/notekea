package app.notekea.clips.data

import app.notekea.core.notes.domain.index.TokenEstimate

/** How many words a page's text is, in any script. */
internal object PageWords {
    // A word is two tokens at least, and a character of a script that writes its words together is one, as
    // [TokenEstimate] has it.
    private const val CHARACTERS_PER_WORD = 2

    /** The words of [text] between spaces, and those of Chinese, Japanese or Thai by their characters. */
    fun of(text: String): Int {
        val unspaced = text.count { TokenEstimate.isUnspaced(it) }
        val spaced = text.split(' ').count { word -> word.isNotEmpty() && word.none { TokenEstimate.isUnspaced(it) } }
        return spaced + (unspaced + CHARACTERS_PER_WORD - 1) / CHARACTERS_PER_WORD
    }
}
