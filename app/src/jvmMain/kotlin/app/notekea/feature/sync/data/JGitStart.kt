package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictCopies
import java.io.File
import java.nio.file.Files
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.ResetCommand
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.revwalk.RevWalk
import org.eclipse.jgit.treewalk.FileTreeIterator
import org.eclipse.jgit.treewalk.TreeWalk
import org.eclipse.jgit.treewalk.filter.PathFilterGroup

/** Kept in the vault's Git config, so an attempt cut short anywhere is undone next time. */
internal class JGitStart(private val git: Git) {
    private val repository = git.repository
    private val vault: File = repository.workTree
    private val aside = VaultAside(vault)
    private val config = repository.config

    val isOpen: Boolean
        get() = config.getBoolean(SECTION, OPEN, false)

    val isGoingBack: Boolean
        get() = folders.isNotEmpty()

    val address: String?
        get() = config.getString(SECTION, null, ADDRESS)

    private val folders: List<String>
        get() = config.getStringList(SECTION, null, FOLDER).toList()

    fun begin(address: String?) {
        config.setBoolean(SECTION, null, OPEN, true)
        config.setString(SECTION, null, ADDRESS, address)
        config.save()
    }

    fun bringing() {
        config.setString(SECTION, null, BRANCH, repository.branch)
        config.setString(SECTION, null, COMMIT, repository.resolve(Constants.HEAD)?.name)
        config.save()
    }

    fun brought() {
        config.setString(SECTION, null, BROUGHT, repository.resolve(Constants.HEAD)?.name)
        config.save()
    }

    fun end() {
        config.unsetSection(SECTION, null)
        config.save()
    }

    /** Stopped half way, it is redone from the start: what was set aside stays until all is back. */
    fun goBack() {
        val branch = config.getString(SECTION, null, BRANCH) ?: return
        val commit = commitOf(COMMIT) ?: return
        val head = repository.resolve(Constants.HEAD) ?: return
        val isAsBefore = head == commit && repository.branch == branch
        if (isAsBefore && !isGoingBack) return

        // With another Git holding the index, a reset would move the branch and leave the files.
        repository.lockDirCache().unlock()

        val brought = commitOf(BROUGHT) ?: head
        val theirs = JGitPending.between(git, brought, commit)
        val touched = JGitPending.uncommitted(git) + JGitPending.between(git, head, brought)
        val deleted = touched.filterNot { File(vault, it).exists() } - theirs

        setAside(touched, commit, brought)
        reset(branch, commit)

        // A file another program holds open is silently skipped by the reset.
        git
            .status()
            .call()
            .untracked
            .filter { it in theirs }
            .forEach { Files.delete(File(vault, it).toPath()) }

        deleted.forEach { File(vault, it).delete() }
        putBack(theirs)
        folders.forEach { File(vault, it).deleteRecursively() }
    }

    private fun commitOf(key: String): ObjectId? = config.getString(SECTION, null, key)?.let { ObjectId.fromString(it) }

    private fun setAside(touched: Set<String>, commit: ObjectId, brought: ObjectId) {
        val folder = aside.freeFolder(ASIDE)
        aside.keep(writtenOf(touched, commit, brought), folder)

        val name = folder.relativeTo(vault).invariantSeparatorsPath
        config.setString(SECTION, null, BROUGHT, brought.name)
        config.setStringList(SECTION, null, FOLDER, (folders + name).distinct())
        config.save()
    }

    private fun writtenOf(
        paths: Set<String>,
        commit: ObjectId,
        brought: ObjectId
    ): List<String> {
        if (paths.isEmpty()) return emptyList()

        return TreeWalk(repository).use { walk ->
            walk.isRecursive = true
            walk.filter = PathFilterGroup.createFromStrings(paths)
            walk.addTree(FileTreeIterator(repository))
            RevWalk(repository).use { commits ->
                walk.addTree(commits.parseCommit(commit).tree)
                walk.addTree(commits.parseCommit(brought).tree)
            }

            buildList {
                while (walk.next()) {
                    val file = walk.getObjectId(0)
                    val isOfGit = file == walk.getObjectId(1) || file == walk.getObjectId(2)
                    if (!isOfGit) add(walk.pathString)
                }
            }
        }
    }

    private fun reset(branch: String, commit: ObjectId) {
        val isElsewhere = repository.branch != branch
        val hasNone = repository.exactRef(Constants.R_HEADS + branch) == null

        if (isElsewhere && hasNone) {
            git
                .branchRename()
                .setOldName(repository.branch)
                .setNewName(branch)
                .call()
        } else if (isElsewhere) {
            repository.updateRef(Constants.HEAD).link(Constants.R_HEADS + branch)
        }

        git
            .reset()
            .setMode(ResetCommand.ResetType.HARD)
            .setRef(commit.name)
            .call()
    }

    private fun putBack(theirs: Set<String>) {
        val taken = theirs.toMutableSet()

        folders.reversed().map { File(vault, it) }.forEach { folder ->
            folder.walkTopDown().filter { it.isFile }.forEach { file ->
                val path = file.relativeTo(folder).invariantSeparatorsPath
                val note = File(vault, path)
                val isFirst = taken.add(path)

                if (isFirst || !note.exists()) {
                    aside.copy(file, note)
                } else if (!aside.isSame(file, note)) {
                    aside.keepBeside(file, File(vault, ConflictCopies.copyOf(RelativePath(path)).value))
                }
            }
        }
    }

    private companion object {
        const val ASIDE = "Sync not connected"
        const val SECTION = "notekea-connecting"
        const val OPEN = "open"
        const val ADDRESS = "address"
        const val BRANCH = "branch"
        const val COMMIT = "commit"
        const val BROUGHT = "brought"
        const val FOLDER = "folder"
    }
}
