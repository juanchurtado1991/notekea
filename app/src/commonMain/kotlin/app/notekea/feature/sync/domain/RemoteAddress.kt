package app.notekea.feature.sync.domain

/**
 * A token in the URL would show in Settings and errors; only web addresses carry one, "ssh://git@host" names a user.
 */
data class RemoteAddress(val url: String, val secret: String?) {
    companion object {
        private val WITH_SECRET = Regex("^(https?://)([^@/\\s]+)@(.+)$", RegexOption.IGNORE_CASE)

        private val PREFIXES = listOf("https://", "file:")

        fun isAddress(url: String): Boolean = PREFIXES.any {
            url.trim().startsWith(it, true)
        }

        fun of(written: String, token: String? = null): RemoteAddress {
            val trimmed = written.trim()
            val typed = token?.takeIf { it.isNotBlank() }

            val match = WITH_SECRET.matchEntire(trimmed) ?: return RemoteAddress(trimmed, typed)

            val (scheme, user, rest) = match.destructured

            return RemoteAddress(
                scheme + rest,
                typed ?: user.substringAfter(delimiter = ':').takeIf { it.isNotBlank() }
            )
        }
    }
}
