package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.RepairChoice
import app.notekea.feature.sync.domain.UnfinishedSync
import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.RebaseCommand
import org.eclipse.jgit.api.ResetCommand
import org.eclipse.jgit.api.Status
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.lib.RepositoryState

/**
 * Nothing is repaired by itself, as a hard reset would lose what was written since; either way the person's text is
 * kept.
 */
internal class JGitRepair(private val git: Git) {
    private val repository = git.repository
    private val vault: File = repository.workTree
    private val aside = VaultAside(vault)

    val isUnfinished: Boolean
        get() = repository.repositoryState != RepositoryState.SAFE &&
            repository.repositoryState != RepositoryState.BARE

    // A rebase detaches HEAD and keeps the branch's name in a file.
    private val branch: String
        get() = REBASE_HEAD_NAMES
            .map { File(repository.directory, it) }
            .firstOrNull { it.isFile }
            ?.readText()
            ?.trim()
            ?.let { Repository.shortenRefName(it) }
            ?: repository.branch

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

    // What was written since the merge stopped is copied to the vault's trash first, then put back.
    private fun keepMine() {
        val status = VaultFiles.statusOf(git)
        val staged = stagedByPerson(status)
        val written = (status.modified + (staged intersect status.added) - status.conflicting)
            .filter { File(vault, it).isFile }

        // Staged over a note, it may hold the marks of the merge.
        val clashing = status.conflicting + staged - written.toSet()

        if (clashing.isNotEmpty()) {
            aside.keep(clashing, aside.freeFolder(REPAIR_FOLDER))
        }

        val folder = aside.freeFolder(REPAIR_FOLDER)
        aside.keep(written, folder)

        undo()

        written.forEach {
            aside.copy(File(folder, it), File(vault, it))
        }

        folder.deleteRecursively()
    }

    // Commits not pushed are read after the rebase or merge is undone, as a cut rebase has not replayed all.
    private fun takeRemote() {
        val trash = aside.freeFolder(REPAIR_FOLDER)
        val status = VaultFiles.statusOf(git)

        aside.keep(status.modified + status.untracked + status.conflicting + stagedByPerson(status), trash)

        undo()

        aside.keep(JGitPending.namesOf(git), trash)

        val remote = repository.resolve("${JGitBranches.REMOTE_REFS}${repository.branch}") ?: return

        VaultMove(git).to(remote)
    }

    // The merge itself stages what only the remote changed.
    private fun stagedByPerson(status: Status): Set<String> {
        val index = repository.readDirCache()
        val merged = GitTree.filesOf(repository, repository.resolve(Constants.MERGE_HEAD))
        return (status.added + status.changed).filterNotTo(mutableSetOf()) {
            index.getEntry(it)?.objectId == merged[it]?.blob
        }
    }

    private fun undo() {
        if (repository.repositoryState.isRebasing) {
            git.rebase().setOperation(RebaseCommand.Operation.ABORT).call()
        }

        if (repository.resolve(Constants.HEAD) == null) return

        git
            .reset()
            .setMode(ResetCommand.ResetType.HARD)
            .setRef(Constants.HEAD)
            .call()
    }

    private companion object {
        const val REPAIR_FOLDER = "Sync repair"

        val REBASE_HEAD_NAMES = listOf("rebase-merge/head-name", "rebase-apply/head-name")
    }
}
