package app.notekea.search.domain

import app.notekea.core.domain.Fnv1a

/**
 * A short fingerprint of a note's text (64-bit FNV-1a plus the length), used to tell whether a saved note changed; not
 * meant to resist forgery.
 */
object ContentHash {
    fun of(text: String): String {
        val hash = text.fold(Fnv1a.START) { hash, char -> Fnv1a.next(hash, char.code.toLong()) }
        return Fnv1a.hexOf(hash) + LENGTH_SEPARATOR + text.length.toString(HEX)
    }

    private const val HEX = 16
    private const val LENGTH_SEPARATOR = "-"
}
