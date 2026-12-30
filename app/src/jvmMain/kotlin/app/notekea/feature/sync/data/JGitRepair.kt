package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.RepairChoice
import app.notekea.feature.sync.domain.UnfinishedSync
import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.Status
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

    val isUnfinished: Boolean
        get() = UnfinishedMerge.isIn(repository)

    /** Closed while it went back to the repository, once the merge itself was undone. */
    val isCutShort: Boolean
        get() = leftTrash != null

    private val leftTrash: String?
        get() = repository.config.getString(SECTION, null, TRASH)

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

        val trash = aside.freeFolder(REPAIR_FOLDER)
        remember(trash.takeIf { choice == RepairChoice.TAKE_REMOTE })
        undo(trash)
        if (choice == RepairChoice.TAKE_REMOTE) takeRemote(trash)
    }

    /** Before the merge is undone the vault is still unfinished, and the person is asked again. */
    fun resume() {
        val trash = leftTrash
        if (trash != null && !isUnfinished) takeRemote(File(vault, trash))
    }

    // One that fails is not tried again on its own: what is written after it would go to the trash too.
    private fun takeRemote(trash: File) {
        try {
            aside.keep(JGitPending.namesOf(git), trash)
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

    // The merge itself stages what only the remote changed.
    private fun stagedByPerson(status: Status): Set<String> {
        val index = repository.readDirCache()
        val merged = GitTree.filesOf(repository, repository.resolve(Constants.MERGE_HEAD))
        return (status.added + status.changed).filterNotTo(mutableSetOf()) {
            index.getEntry(it)?.objectId == merged[it]?.blob
        }
    }

    // The files first and Git's own marks last, so one cut short is still unfinished.
    private fun undo(trash: File) {
        val commit = commitBefore() ?: return

        // With another Git at work, nothing can be undone.
        HeldIndex.of(repository) {}

        val status = VaultFiles.statusOf(git)
        val staged = stagedByPerson(status)

        // Staged over a note, it may hold the marks of the merge.
        val clashing = status.conflicting + (staged - status.added - status.modified)
        VaultMove(git).mend(GitTree.stagedFilesOf(repository) - staged, commit, clashing, trash)

        HeldIndex.of(repository) { index -> restore(index, commit) }

        val folder = rebaseFolder
        if (folder != null) endRebase(folder, commit)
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
    }

    private companion object {
        const val REPAIR_FOLDER = "Sync repair"
        const val REBASED = "head-name"
        const val STASH = "autostash"
        const val SECTION = "notekea-repairing"
        const val TRASH = "trash"

        val REBASE_FOLDERS = listOf("rebase-merge", "rebase-apply")
    }
}
