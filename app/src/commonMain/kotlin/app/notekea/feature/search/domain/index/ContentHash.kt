package app.notekea.feature.search.domain.index

import app.notekea.core.common.Fnv1a

object ContentHash {
    fun of(text: String): String {
        val hash = text.fold(Fnv1a.START) { hash, char -> Fnv1a.next(hash, char.code.toLong()) }
        return Fnv1a.hexOf(hash) + LENGTH_SEPARATOR + text.length.toString(HEX)
    }

    private const val HEX = 16
    private const val LENGTH_SEPARATOR = "-"
}
