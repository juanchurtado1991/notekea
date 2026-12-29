package app.notekea.sync.data

import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.ConflictCopies
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.ResetCommand
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.revwalk.RevWalk
import org.eclipse.jgit.treewalk.FileTreeIterator
import org.eclipse.jgit.treewalk.TreeWalk
import org.eclipse.jgit.treewalk.filter.PathFilterGroup
import java.io.File
import java.nio.file.Files

/**
 * Where a vault stands while another remote is tried: its [address], its branch and commit before the notes of the
 * other are brought in, the commit they were brought to, and what is set aside while it goes back. Kept in the vault's
 * own Git settings, so an attempt cut short anywhere is taken back the next time.
 */
internal class JGitStart(private val git: Git) {
    private val repository = git.repository
    private val vault: File = repository.workTree
    private val aside = VaultAside(vault)
    private val config = repository.config

    /** Whether an attempt began and did not [end]. */
    val isOpen: Boolean
        get() = config.getBoolean(SECTION, OPEN, false)

    /** Whether [goBack] began and may have stopped half way. */
    val isGoingBack: Boolean
        get() = folders.isNotEmpty()

    /** The remote the vault synced with; null for none. */
    val address: String?
        get() = config.getString(SECTION, null, ADDRESS)

    private val folders: List<String>
        get() = config.getStringList(SECTION, null, FOLDER).toList()

    fun begin(address: String?) {
        config.setBoolean(SECTION, null, OPEN, true)
        config.setString(SECTION, null, ADDRESS, address)
        config.save()
    }

    /** The vault, all of it committed, is about to get the other remote's notes. */
    fun bringing() {
        config.setString(SECTION, null, BRANCH, repository.branch)
        config.setString(SECTION, null, COMMIT, repository.resolve(Constants.HEAD)?.name)
        config.save()
    }

    /** The other remote's notes are in: what is committed from here on is the person's. */
    fun brought() {
        config.setString(SECTION, null, BROUGHT, repository.resolve(Constants.HEAD)?.name)
        config.save()
    }

    fun end() {
        config.unsetSection(SECTION, null)
        config.save()
    }

    /**
     * The branch, its commits and the files as they were, and on them what was written since, committed or not. A note
     * that the remote had changed too goes back as it was, with what was written on the remote's version in its conflict
     * copy. Stopped half way, it is done again from the start: what was set aside stays until all of it is back.
     */
    fun goBack() {
        val branch = config.getString(SECTION, null, BRANCH) ?: return
        val commit = commitOf(COMMIT) ?: return
        val head = repository.resolve(Constants.HEAD) ?: return
        val isAsBefore = head == commit && repository.branch == branch
        if (isAsBefore && !isGoingBack) return

        // While another Git holds the index, a reset would move the branch and leave the files.
        repository.lockDirCache().unlock()

        val brought = commitOf(BROUGHT) ?: head
        val theirs = JGitPending.between(git, brought, commit)
        val written = JGitPending.uncommitted(git) + LargeFiles.reachedBy(git, commit)
        val touched = written + JGitPending.between(git, head, brought)
        val deleted = touched.filterNot { File(vault, it).exists() } - theirs

        setAside(touched, commit, brought)
        reset(branch, commit)

        // One that another program holds open is left by the reset, which says nothing.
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

    // Those of [paths] that hold neither commit's version: with the files half way back, the rest are Git's.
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

    // The last written goes in its note, whatever else was written of it beside.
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
