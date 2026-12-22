package app.notekea.sync.domain

import app.notekea.core.web.domain.WebHost

/**
 * GitHub asks a repository to stay under about 1 GB, which a vault with videos passes; vaults synced elsewhere are not
 * warned.
 */
object GitHubLimits {
    const val REPOSITORY_BYTES = 1_000_000_000L

    private const val HOST = "github.com"

    fun isGitHub(url: String): Boolean = WebHost.of(url) == HOST

    /** Whether a vault of [bytes] synced with [url] may be too large for GitHub's free account. */
    fun isOver(url: String, bytes: Long?): Boolean =
        bytes != null &&
            bytes > REPOSITORY_BYTES &&
            isGitHub(url.trim())
}
