package app.notekea.feature.sync.domain

import app.notekea.core.web.domain.WebHost

object GitHubLimits {
    const val REPOSITORY_BYTES = 1_000_000_000L

    private const val HOST = "github.com"

    fun isGitHub(url: String): Boolean = WebHost.of(url) == HOST

    fun isOver(url: String, bytes: Long?): Boolean =
        bytes != null &&
            bytes > REPOSITORY_BYTES &&
            isGitHub(url.trim())
}
