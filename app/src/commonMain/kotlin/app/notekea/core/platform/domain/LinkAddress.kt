package app.notekea.core.platform.domain

/** An address as a note or a web page writes it, made one the system can take. */
object LinkAddress {
    private const val ESCAPE = '%'
    private const val FRAGMENT = '#'
    private const val HEX_DIGITS = 2
    private const val HEX_RADIX = 16
    private const val BYTE_MASK = 0xFF
    private const val LAST_ASCII = '\u007F'
    private const val AUTHORITY_ONLY = "[]"
    private const val PUNCTUATION = "-._~:/?@!$&'()*+,;="

    // What an address up to its first `/`, `?` or `#` is: `https://[::1]:80`.
    private val WITH_AUTHORITY = Regex("^[A-Za-z][A-Za-z0-9+.-]*://[^/?#]*")
    private val SCHEME = Regex("^([A-Za-z][A-Za-z0-9+.-]*):")

    private const val FILE_SCHEME = "file"

    // What only shows a page, a new message or a note. Any other scheme starts an app with what a note's text says.
    private val SHOWN_SCHEMES = setOf("http", "https", "mailto", "obsidian")

    /** Whether [address] leads to a file or a program of this computer; `C:` is a disk, no scheme. */
    fun isLocal(address: String): Boolean = schemeOf(address)?.let { it == FILE_SCHEME || it.length == 1 } == true

    /** Whether [address] opens an app Notekea does not know, which only the person may choose to do. */
    fun needsYes(address: String): Boolean {
        val scheme = schemeOf(address) ?: return false
        return !isLocal(address) && scheme !in SHOWN_SCHEMES
    }

    private fun schemeOf(address: String): String? = SCHEME
        .find(address)
        ?.groupValues
        ?.get(1)
        ?.lowercase()

    /** [address] with what no URI may hold percent-encoded; what is encoded already is left as it is. */
    fun encoded(address: String): String {
        val authorityEnd = WITH_AUTHORITY.find(address)?.value?.length ?: 0
        val fragmentStart = address.indexOf(FRAGMENT)

        return buildString {
            var index = 0

            while (index < address.length) {
                val char = address[index]
                val isPair = char.isHighSurrogate() && address.getOrNull(index + 1)?.isLowSurrogate() == true
                val end = index + if (isPair) 2 else 1

                val isKept = when (char) {
                    ESCAPE -> isEscape(address, index)
                    else -> index == fragmentStart || isLegal(char, index < authorityEnd)
                }

                if (isKept) append(char) else appendEncoded(address.substring(index, end))
                index = if (isKept) index + 1 else end
            }
        }
    }

    // A site's own name may be in any letters (`https://españa.es`): encoded, no site has it.
    private fun isLegal(char: Char, isInAuthority: Boolean): Boolean = when {
        char > LAST_ASCII || char in AUTHORITY_ONLY -> isInAuthority
        else -> char.isLetterOrDigit() || char in PUNCTUATION
    }

    private fun isEscape(address: String, index: Int): Boolean {
        val digits = address.drop(index + 1).take(HEX_DIGITS)
        return digits.length == HEX_DIGITS && digits.all { it.digitToIntOrNull(HEX_RADIX) != null }
    }

    private fun StringBuilder.appendEncoded(text: String) = text.encodeToByteArray().forEach { byte ->
        val hex = (byte.toInt() and BYTE_MASK).toString(HEX_RADIX).uppercase().padStart(HEX_DIGITS, '0')
        append(ESCAPE).append(hex)
    }
}
