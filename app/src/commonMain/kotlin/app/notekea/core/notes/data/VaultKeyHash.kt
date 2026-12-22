package app.notekea.core.notes.data

import app.notekea.core.domain.Fnv1a

/** A vault path hashed with 64-bit FNV-1a, in hexadecimal: the same on every platform and run. */
object VaultKeyHash {
    private const val BYTE_MASK = 0xFFL

    fun of(vaultPath: String): String = vaultPath
        .encodeToByteArray()
        .fold(Fnv1a.START) { hash, byte ->
            Fnv1a.next(hash, byte.toLong() and BYTE_MASK)
        }.let(Fnv1a::hexOf)

    /** `bookmarks.<hash>` for [prefix] `bookmarks.`, then [suffix]. */
    fun keyOf(prefix: String, vaultPath: String, suffix: String = ""): String = prefix + of(vaultPath) + suffix
}
