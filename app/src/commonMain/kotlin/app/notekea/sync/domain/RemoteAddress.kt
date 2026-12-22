package app.notekea.sync.domain

/**
 * A remote's address apart from the token it may be written with ("https://ghp_x@github.com/me/notes"): the [url] is
 * kept and shown, the [secret] goes to the keychain. Kept whole, it would show the token in Settings and in errors.
 * Only a web address carries one: "ssh://git@host" names a user.
 */
data class RemoteAddress(
    val url: String,
    val secret: String?
) {
    companion object {
        private val WITH_SECRET = Regex(
            "^(https?://)([^@/\\s]+)@(.+)$",
            RegexOption.IGNORE_CASE
        )

        // HTTPS for a real remote; a local one (file:) for trying sync with a folder on this computer.
        private val PREFIXES = listOf("https://", "file:")

        fun isAddress(url: String): Boolean = PREFIXES.any {
            url.trim().startsWith(it, true)
        }

        /** The address [written], with the [token] typed beside it, or else the one written in it. */
        fun of(written: String, token: String? = null): RemoteAddress {
            val trimmed = written.trim()
            val typed = token?.takeIf { it.isNotBlank() }

            val match = WITH_SECRET.matchEntire(trimmed) ?: return RemoteAddress(
                trimmed,
                typed
            )

            val (scheme, user, rest) = match.destructured

            return RemoteAddress(
                scheme + rest,
                // "user:token" keeps the token; a token alone is written as the user.
                typed ?: user.substringAfter(delimiter = ':').takeIf { it.isNotBlank() }
            )
        }
    }
}
