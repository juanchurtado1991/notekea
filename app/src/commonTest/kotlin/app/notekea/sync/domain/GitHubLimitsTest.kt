package app.notekea.sync.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class GitHubLimitsTest {
    // An SSH address and one with a port were not known as GitHub's, so a vault too large was not warned of.
    @Test
    fun `a repository on GitHub is known however its address is written`() {
        val addresses = listOf(
            "https://github.com/ana/notes.git",
            "https://ana@www.GitHub.com/ana/notes",
            "https://github.com:443/ana/notes",
            "git@github.com:ana/notes.git",
            "https://gitlab.com/github.com/notes",
            "https://github.com.evil.org/notes"
        )

        assertEquals(
            listOf(true, true, true, true, false, false),
            addresses.map { GitHubLimits.isGitHub(it) }
        )
    }
}
