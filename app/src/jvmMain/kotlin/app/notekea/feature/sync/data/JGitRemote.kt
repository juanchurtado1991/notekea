package app.notekea.feature.sync.data

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.transport.CredentialsProvider
import org.eclipse.jgit.transport.RefSpec
import org.eclipse.jgit.transport.RemoteRefUpdate
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider

internal class JGitRemote(private val git: Git, private val token: String? = null) {
    private val repository = git.repository

    val address: String?
        get() = repository.config.getString(REMOTE, ORIGIN, URL)

    private val credentials: CredentialsProvider?
        get() = token?.takeIf { it.isNotBlank() }?.let { UsernamePasswordCredentialsProvider(TOKEN_USER, it) }

    fun pointTo(url: String) {
        if (address != url) JGitBranches.forgetRemote(git)
        val config = repository.config

        config.setString(REMOTE, ORIGIN, URL, url)
        config.setString(REMOTE, ORIGIN, FETCH, "+refs/heads/*:${JGitBranches.REMOTE_REFS}*")
        config.save()
    }

    fun fetch() {
        git
            .fetch()
            .setRemote(ORIGIN)
            // A branch the remote no longer has must not count as holding our commits.
            .setRemoveDeletedRefs(true)
            // A silent network must end the sync with an error, not hang it.
            .setTimeout(NETWORK_SECONDS)
            .setCredentialsProvider(credentials)
            .call()
    }

    fun push() {
        val head = repository.resolve(Constants.HEAD) ?: return
        val branch = repository.branch

        // With nothing to push, no write is asked, so a read-only repository still connects.
        val isUpToDate = head == repository.resolve(JGitBranches.REMOTE_REFS + branch)
        if (!isUpToDate) send(branch)
        track(branch)
    }

    private fun send(branch: String) {
        val results = git
            .push()
            .setRemote(ORIGIN)
            .setTimeout(NETWORK_SECONDS)
            .setRefSpecs(RefSpec("refs/heads/$branch:refs/heads/$branch"))
            .setCredentialsProvider(credentials)
            .call()

        val refused = results.flatMap { it.remoteUpdates }.firstOrNull {
            it.status != RemoteRefUpdate.Status.OK && it.status != RemoteRefUpdate.Status.UP_TO_DATE
        }

        if (refused != null) {
            throw PushRefusedException(refused.status, refused.message, results.joinToString("\n") { it.messages })
        }
    }

    private fun track(branch: String) {
        repository.config.apply {
            setString(BRANCH, branch, REMOTE, ORIGIN)
            setString(BRANCH, branch, MERGE, "refs/heads/$branch")
            save()
        }
    }

    private companion object {
        const val NETWORK_SECONDS = 60
        const val ORIGIN = "origin"
        const val REMOTE = "remote"
        const val BRANCH = "branch"
        const val MERGE = "merge"
        const val URL = "url"
        const val FETCH = "fetch"
        const val TOKEN_USER = "x-access-token"
    }
}
