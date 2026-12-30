package app.notekea.core.platform.data

import java.security.MessageDigest

object Sha256 {
    private const val ALGORITHM = "SHA-256"
    private const val HEX = "%02x"

    fun digest(): MessageDigest = MessageDigest.getInstance(ALGORITHM)

    fun of(bytes: ByteArray): ByteArray = digest().digest(bytes)

    fun hexOf(hash: ByteArray): String = hash.joinToString("") { HEX.format(it) }
}
