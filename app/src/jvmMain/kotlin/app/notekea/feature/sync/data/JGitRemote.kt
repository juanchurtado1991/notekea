package app.notekea.feature.sync.data

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.transport.CredentialsProvider
import org.eclipse.jgit.transport.RefSpec
import org.eclipse.jgit.transport.RemoteConfig
import org.eclipse.jgit.transport.RemoteRefUpdate
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider

internal class JGitRemote(private val git: Git, private val token: String? = null) {
    private val repository = git.repository

    val address: String?
        get() = repository.config.getString(REMOTE, ORIGIN, URL)

    private val credentials: CredentialsProvider?
        get() = token?.takeIf { it.isNotBlank() }?.let { UsernamePasswordCredentialsProvider(TOKEN_USER, it) }

    /** The person's own lines stay: what a sync brings and sends is told each time. */
    fun pointTo(url: String) {
        if (address != url) JGitBranches.forgetRemote(git)
        val config = repository.config
        config.setString(REMOTE, ORIGIN, URL, url)
        if (config.getStringList(REMOTE, ORIGIN, FETCH).isEmpty()) config.setString(REMOTE, ORIGIN, FETCH, BRANCHES)
        config.save()
    }

    fun fetch() {
        git
            .fetch()
            .setRemote(ORIGIN)
            .setRefSpecs(RefSpec(BRANCHES))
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
        if (!isUpToDate) send(head, branch)
        track(branch)
    }

    // To its address and not by its name, which may send to another one (pushurl).
    private fun send(head: ObjectId, branch: String) {
        val sent = JGitBranches.REMOTE_REFS + branch
        val known = repository.resolve(sent)
        val origin = RemoteConfig(repository.config, ORIGIN).urIs.first()

        val results = git
            .push()
            .setRemote(origin.toPrivateString())
            .setTimeout(NETWORK_SECONDS)
            .setRefSpecs(RefSpec("${head.name}:refs/heads/$branch"))
            .setCredentialsProvider(credentials)
            .call()

        val refused = results.flatMap { it.remoteUpdates }.firstOrNull {
            it.status != RemoteRefUpdate.Status.OK && it.status != RemoteRefUpdate.Status.UP_TO_DATE
        }

        if (refused != null) {
            throw PushRefusedException(refused.status, refused.message, results.joinToString("\n") { it.messages })
        }

        GitRefs.point(repository, sent, head, SENT, known)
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
        const val BRANCHES = "+refs/heads/*:${JGitBranches.REMOTE_REFS}*"
        const val SENT = "Notekea: sent"
        const val TOKEN_USER = "x-access-token"
    }
}
