package app.notekea.search.domain

/**
 * A short fingerprint of a note's text (64-bit FNV-1a plus the length), used to tell whether a saved note changed; not
 * meant to resist forgery.
 */
object ContentHash {
    fun of(text: String): String {
        var hash = OFFSET_BASIS

        text.forEach { char -> hash = (hash xor char.code.toLong()) * PRIME }

        return hash.toULong().toString(radix = HEX) + LENGTH_SEPARATOR +
            text.length.toString(HEX)
    }

    private const val OFFSET_BASIS = -0x340d631b7bdddcdbL
    private const val PRIME = 0x100000001b3L
    private const val HEX = 16
    private const val LENGTH_SEPARATOR = "-"
}
