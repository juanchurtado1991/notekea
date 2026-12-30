package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.RepairChoice
import app.notekea.feature.sync.domain.UnfinishedSync
import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.dircache.DirCache
import org.eclipse.jgit.dircache.DirCacheEntry
import org.eclipse.jgit.errors.LockFailedException
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.RefUpdate
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.util.FileUtils

/** Nothing is repaired by itself, as only the person knows which side they want; either way their text is kept. */
internal class JGitRepair(private val git: Git) {
    private val repository = git.repository
    private val vault: File = repository.workTree
    private val aside = VaultAside(vault)

    private val merge = UnfinishedMerge(repository)

    val isUnfinished: Boolean
        get() = merge.isThere

    /** Closed while it went back to the repository, once the merge itself was undone. */
    val isCutShort: Boolean
        get() = leftTrash != null

    private val leftTrash: String?
        get() = repository.config.getString(SECTION, null, TRASH)

    private val branch: String
        get() = merge.rebasedBranch?.let(Repository::shortenRefName) ?: repository.branch

    fun unfinished(): UnfinishedSync? {
        if (!isUnfinished) return null
        merge.refuseUnknown()

        val changed = JGitPending.namesOf(git = git, branch = branch) + VaultFiles.statusOf(git).conflicting

        return UnfinishedSync(changed.sorted().map { RelativePath(it) })
    }

    fun repair(choice: RepairChoice) {
        merge.refuseUnknown()
        if (!isUnfinished) return

        val trash = aside.freeRepairFolder()
        undo(trash)
        if (choice == RepairChoice.KEEP_MINE) return

        // Not before: until the merge is undone the person is asked again, or ends it with their own Git.
        remember(trash)
        takeRemote(trash)
    }

    fun resume() {
        val trash = leftTrash
        if (trash != null && !isUnfinished) takeRemote(File(vault, trash))
    }

    // One that fails is not tried again on its own: what is written after it would go to the trash too.
    private fun takeRemote(trash: File) {
        try {
            val remote = repository.resolve("${JGitBranches.REMOTE_REFS}${repository.branch}") ?: return
            VaultMove(git).toDiscarding(remote, JGitPending.uncommitted(git), trash)
        } finally {
            remember(null)
        }
    }

    private fun remember(trash: File?) {
        if (trash == null && leftTrash == null) return
        val config = repository.config

        if (trash == null) {
            config.unsetSection(SECTION, null)
        } else {
            config.setString(SECTION, null, TRASH, trash.relativeTo(vault).invariantSeparatorsPath)
        }

        config.save()
    }

    // The files first and Git's own marks last, so one cut short is still unfinished.
    private fun undo(trash: File) {
        val commit = commitBefore() ?: return

        // With another Git at work, nothing can be undone.
        HeldIndex.of(repository) {}

        val status = VaultFiles.statusOf(git)
        SeenRules(git).keepUncovered(status)
        VaultMove(git).mend(GitTree.stagedFilesOf(repository), commit, status.conflicting, trash)
        HeldIndex.of(repository) { index -> restore(index, commit) }

        // Taken as written now: the marks that end the merge go last.
        merge.stash?.let { VaultMove(git).unstash(it, commit) }
        merge.forgetStash()
        val folder = merge.rebaseFolder
        merge.rebasedBranch?.let(::followBranch)
        repository.writeCherryPickHead(null)
        repository.writeRevertHead(null)
        repository.writeMergeHeads(null)
        repository.writeMergeCommitMsg(null)
        folder?.let { FileUtils.delete(it, FileUtils.RECURSIVE) }
    }

    private fun restore(index: DirCache, commit: ObjectId) {
        val entries = index.builder()

        GitTree.filesOf(repository, commit).forEach { (path, file) ->
            val entry = DirCacheEntry(path)
            entry.fileMode = file.mode
            entry.setObjectId(file.blob)
            entries.add(entry)
        }

        check(entries.commit()) { JGitCommit.INDEX_NOT_WRITTEN }
    }

    // A rebase moves the branch only once it ends.
    private fun commitBefore(): ObjectId? = repository.resolve(merge.rebasedBranch ?: Constants.HEAD)

    private fun followBranch(branch: String) {
        val linked = repository.updateRef(Constants.HEAD).link(branch)
        if (linked == RefUpdate.Result.LOCK_FAILURE) throw LockFailedException(File(vault, Constants.DOT_GIT))
    }

    private companion object {
        const val SECTION = "notekea-repairing"
        const val TRASH = "trash"
    }
}
