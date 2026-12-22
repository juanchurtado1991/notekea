package app.notekea.core.platform.data

import java.security.MessageDigest

/** SHA-256 with the JDK, and a hash written in lowercase hexadecimal. */
object Sha256 {
    private const val ALGORITHM = "SHA-256"
    private const val HEX = "%02x"

    /** A digest to feed piece by piece, as a large file is read. */
    fun digest(): MessageDigest = MessageDigest.getInstance(ALGORITHM)

    fun of(bytes: ByteArray): ByteArray = digest().digest(bytes)

    fun hexOf(hash: ByteArray): String = hash.joinToString("") { HEX.format(it) }
}
