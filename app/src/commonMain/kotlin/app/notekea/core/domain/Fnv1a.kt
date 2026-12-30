package app.notekea.core.domain

/** The hash must be the same on every platform and run: stored things are named by it. */
internal object Fnv1a {
    const val START = -0x340d631b7bdddcdbL
    private const val PRIME = 0x100000001b3L
    private const val HEX_RADIX = 16

    fun next(hash: Long, unit: Long): Long = (hash xor unit) * PRIME

    fun hexOf(hash: Long): String = hash.toULong().toString(HEX_RADIX)
}
