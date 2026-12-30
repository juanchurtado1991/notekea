package app.notekea.feature.clips.data

import app.notekea.core.notes.domain.index.TokenEstimate

internal object PageWords {
    private const val CHARACTERS_PER_WORD = 2

    fun of(text: String): Int {
        val unspaced = text.count { TokenEstimate.isUnspaced(it) }
        val spaced = text.split(' ').count { word -> word.isNotEmpty() && word.none { TokenEstimate.isUnspaced(it) } }
        return spaced + (unspaced + CHARACTERS_PER_WORD - 1) / CHARACTERS_PER_WORD
    }
}
