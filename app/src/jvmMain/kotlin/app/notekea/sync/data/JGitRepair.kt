package app.notekea.sync.data

import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.RepairChoice
import app.notekea.sync.domain.UnfinishedSync
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.RebaseCommand
import org.eclipse.jgit.api.ResetCommand
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.lib.RepositoryState
import java.io.File

/**
 * A vault left in the middle of a merge or a rebase, when the app was killed: its notes may carry Git's conflict
 * marks, and a sync would commit them. Nothing is repaired by itself, a hard reset would lose what was written
 * since: the person chooses, and either way what they wrote is kept somewhere.
 */
internal class JGitRepair(private val git: Git) {
    private val repository = git.repository
    private val vault: File = repository.workTree
    private val aside = VaultAside(vault)

    val isUnfinished: Boolean
        get() = repository.repositoryState != RepositoryState.SAFE &&
            repository.repositoryState != RepositoryState.BARE

    // The branch being synced. A rebase leaves HEAD detached, its name a commit's, and keeps the branch's in a file.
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

        // The notes Git marked as clashing are among them: they were changed on both sides.
        val changed = JGitPending.namesOf(
            git = git,
            branch = branch
        ) + git.status().call().conflicting

        return UnfinishedSync(changed.sorted().map { RelativePath(it) })
    }

    fun repair(choice: RepairChoice) {
        if (!isUnfinished) return

        LargeFiles.keptAside(git) {
            when (choice) {
                RepairChoice.KEEP_MINE -> keepMine()
                RepairChoice.TAKE_REMOTE -> takeRemote()
            }
        }
    }

    // What was written here after the merge stopped (changed in the folder, not by the merge) is set aside in the
    // vault's trash, where it stays if anything fails before all of it is back, the merge undone to the last commit
    // made here, and those files put back. The notes Git marked as clashing go back to that commit too: the next sync
    // meets the remote's side again and keeps both, as any conflict. What they held, the person's own hand on them
    // included, is copied to the vault's trash first.
    private fun keepMine() {
        val status = git.status().call()
        val written = (status.modified - status.conflicting).filter { File(vault, it).isFile }
        val clashing = status.conflicting

        if (clashing.isNotEmpty()) {
            aside.keep(clashing, aside.freeFolder(REPAIR_FOLDER))
        }

        val folder = aside.freeFolder(REPAIR_FOLDER)
        aside.keep(written, folder)

        undo()

        written.forEach {
            aside.copy(
                File(folder, it),
                File(vault, it)
            )
        }

        folder.deleteRecursively()
    }

    // Everything changed here is copied to the vault's trash, then the vault is the remote's last commit. What is
    // written in the folder now goes first, as the person left it; the commits not pushed are read once the rebase
    // or the merge is undone, as a rebase cut short has not replayed them all yet.
    private fun takeRemote() {
        val trash = aside.freeFolder(REPAIR_FOLDER)
        val status = git.status().call()

        aside.keep(
            status.modified + status.untracked + status.conflicting,
            trash
        )

        undo()

        aside.keep(
            JGitPending.namesOf(git),
            trash
        )

        val remote = repository.resolve("${JGitBranches.REMOTE_REFS}${repository.branch}") ?: return

        git
            .reset()
            .setMode(ResetCommand.ResetType.HARD)
            .setRef(remote.name)
            .call()
    }

    // Back to the last commit made here, out of the merge or the rebase.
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

        // Where a rebase keeps the name of the branch it took HEAD from (JGit's merge rebase, Git's apply).
        val REBASE_HEAD_NAMES = listOf("rebase-merge/head-name", "rebase-apply/head-name")
    }
}
