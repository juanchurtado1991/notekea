package app.notekea.core.notes.data

/** A vault path hashed with 64-bit FNV-1a, in hexadecimal: the same on every platform and run. */
object VaultKeyHash {
    private const val BYTE_MASK = 0xFFL
    private const val FNV_OFFSET_BASIS = -0x340d631b7bdddcdbL
    private const val FNV_PRIME = 0x100000001b3L
    private const val HEX_RADIX = 16

    fun of(vaultPath: String): String = vaultPath
        .encodeToByteArray()
        .fold(initial = FNV_OFFSET_BASIS) { hash, byte ->
            (hash xor (byte.toLong() and BYTE_MASK)) * FNV_PRIME
        }.toULong()
        .toString(HEX_RADIX)

    /** `bookmarks.<hash>` for [prefix] `bookmarks.`, then [suffix]. */
    fun keyOf(prefix: String, vaultPath: String, suffix: String = ""): String = prefix + of(vaultPath) + suffix
}
