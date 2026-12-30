package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.RepairChoice
import app.notekea.feature.sync.domain.UnfinishedSync
import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.ResetCommand
import org.eclipse.jgit.api.Status
import org.eclipse.jgit.errors.LockFailedException
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.RefUpdate
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.lib.RepositoryState
import org.eclipse.jgit.util.FileUtils

/** Nothing is repaired by itself, as only the person knows which side they want; either way their text is kept. */
internal class JGitRepair(private val git: Git) {
    private val repository = git.repository
    private val vault: File = repository.workTree
    private val aside = VaultAside(vault)

    val isUnfinished: Boolean
        get() = repository.repositoryState != RepositoryState.SAFE &&
            repository.repositoryState != RepositoryState.BARE

    private val rebaseFolder: File?
        get() = REBASE_FOLDERS.map { File(repository.directory, it) }.firstOrNull { it.isDirectory }

    // A rebase detaches HEAD and keeps the branch's name in a file.
    private val rebasedBranch: String?
        get() = rebaseFolder
            ?.let { File(it, REBASED) }
            ?.takeIf { it.isFile }
            ?.readText()
            ?.trim()

    private val branch: String
        get() = rebasedBranch?.let(Repository::shortenRefName) ?: repository.branch

    fun unfinished(): UnfinishedSync? {
        if (!isUnfinished) return null

        val changed = JGitPending.namesOf(git = git, branch = branch) + VaultFiles.statusOf(git).conflicting

        return UnfinishedSync(changed.sorted().map { RelativePath(it) })
    }

    fun repair(choice: RepairChoice) {
        if (!isUnfinished) return

        when (choice) {
            RepairChoice.KEEP_MINE -> keepMine()
            RepairChoice.TAKE_REMOTE -> takeRemote()
        }
    }

    private fun keepMine() = undo(aside.freeFolder(REPAIR_FOLDER))

    // Commits not pushed are read after the rebase or merge is undone, as a cut rebase has not replayed all.
    private fun takeRemote() {
        val trash = aside.freeFolder(REPAIR_FOLDER)
        undo(trash)
        aside.keep(JGitPending.namesOf(git), trash)
        val remote = repository.resolve("${JGitBranches.REMOTE_REFS}${repository.branch}") ?: return
        VaultMove(git).toDiscarding(remote, JGitPending.uncommitted(git), trash)
    }

    // The merge itself stages what only the remote changed.
    private fun stagedByPerson(status: Status): Set<String> {
        val index = repository.readDirCache()
        val merged = GitTree.filesOf(repository, repository.resolve(Constants.MERGE_HEAD))
        return (status.added + status.changed).filterNotTo(mutableSetOf()) {
            index.getEntry(it)?.objectId == merged[it]?.blob
        }
    }

    // The files first and Git's own marks last, so one cut short is still unfinished. JGit would write over a file saved
    // meanwhile, so all it does is the index.
    private fun undo(trash: File) {
        val commit = commitBefore() ?: return
        val status = VaultFiles.statusOf(git)
        val staged = stagedByPerson(status)

        // Staged over a note, it may hold the marks of the merge.
        val clashing = status.conflicting + (staged - status.added - status.modified)
        VaultMove(git).mend(GitTree.stagedFilesOf(repository) - staged, commit, clashing, trash)

        git
            .reset()
            .setMode(ResetCommand.ResetType.MIXED)
            .setRef(commit.name)
            .call()

        rebaseFolder?.let { endRebase(it, commit) }
    }

    // A rebase moves the branch only once it ends.
    private fun commitBefore(): ObjectId? = rebasedBranch?.let { repository.resolve(it) ?: repository.readOrigHead() }
        ?: repository.resolve(Constants.HEAD)

    private fun endRebase(folder: File, commit: ObjectId) {
        val stash = File(folder, STASH)
            .takeIf { it.isFile }
            ?.readText()
            ?.trim()
            ?.let(ObjectId::fromString)
        if (stash != null && repository.objectDatabase.has(stash)) VaultMove(git).unstash(stash, commit)

        rebasedBranch?.takeIf { it.startsWith(Constants.R_HEADS) }?.let {
            val linked = repository.updateRef(Constants.HEAD).link(it)
            if (linked == RefUpdate.Result.LOCK_FAILURE) throw LockFailedException(File(vault, Constants.DOT_GIT))
        }

        repository.writeCherryPickHead(null)
        repository.writeMergeHeads(null)
        repository.writeMergeCommitMsg(null)
        FileUtils.delete(folder, FileUtils.RECURSIVE)
    }

    private companion object {
        const val REPAIR_FOLDER = "Sync repair"
        const val REBASED = "head-name"
        const val STASH = "autostash"

        val REBASE_FOLDERS = listOf("rebase-merge", "rebase-apply")
    }
}
