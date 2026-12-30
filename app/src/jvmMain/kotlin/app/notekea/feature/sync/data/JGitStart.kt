package app.notekea.feature.sync.data

import co.touchlab.kermit.Logger
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import org.eclipse.jgit.api.Git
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
    private val logger = Logger.withTag("Sync")

    val isOpen: Boolean
        get() = config.getBoolean(SECTION, OPEN, false)

    val isGoingBack: Boolean
        get() = folders.isNotEmpty()

    val address: String?
        get() = config.getString(SECTION, null, ADDRESS)

    /** The ignored notes the remote holds too, with the same text: Git would call them its own. */
    val ignoredAlike: Set<String>
        get() = ignored.filter { (path, place) -> path == place }.keys

    private val folders: List<String>
        get() = valuesOf(FOLDER)

    private val ignored: Map<String, String>
        get() = valuesOf(IGNORED).zip(valuesOf(PLACE)).toMap()

    fun begin(address: String?) {
        config.setBoolean(SECTION, null, OPEN, true)
        config.setString(SECTION, null, ADDRESS, address)
        config.save()
    }

    fun bringing() {
        config.setString(SECTION, null, BRANCH, repository.branch)
        saved()
    }

    /** The last commit of the person's own, to go back to: one that is not told would be taken for the remote's. */
    fun saved() {
        config.setString(SECTION, null, COMMIT, repository.resolve(Constants.HEAD)?.name)
        config.save()
    }

    fun brought() {
        config.setString(SECTION, null, BROUGHT, repository.resolve(Constants.HEAD)?.name)
        config.save()
    }

    /** The remote brings a note where an ignored one is, kept at [place] meanwhile. */
    fun meetIgnored(path: String, place: String) {
        if (!isOpen) return
        val met = ignored + (path to place)
        config.setStringList(SECTION, null, IGNORED, met.keys.toList())
        config.setStringList(SECTION, null, PLACE, met.values.toList())
        config.save()
    }

    fun end() {
        config.unsetSection(SECTION, null)
        config.save()
    }

    /** Stopped half way, it is redone from the start: what was set aside stays until all is back. */
    fun goBack() {
        goBackToBranch()

        ignored.filter { (path, place) -> path != place && File(vault, place).exists() }.forEach { (path, place) ->
            if (!File(vault, path).exists()) {
                Files.createDirectories(File(vault, path).parentFile.toPath())
                Files.move(File(vault, place).toPath(), File(vault, path).toPath())
                JGitExclude.release(git, listOf(place))
            }
        }
    }

    private fun goBackToBranch() {
        val branch = config.getString(SECTION, null, BRANCH) ?: return
        val commit = commitOf(COMMIT) ?: return
        val head = repository.resolve(Constants.HEAD) ?: return
        val isAsBefore = head == commit && repository.branch == branch
        if (isAsBefore && !isGoingBack) return

        // With another Git holding the index, nothing can be taken back.
        repository.lockDirCache().unlock()

        val brought = commitOf(BROUGHT) ?: head
        val touched = JGitPending.uncommitted(git) + JGitPending.between(git, head, brought)

        setAside(touched, commit, brought)
        val move = VaultMove(git)
        move.back(brought, commit)
        follow(branch)
        move.point(repository.fullBranch, commit, repository.resolve(Constants.HEAD))
        putBack()
        folders.forEach { delete(File(vault, it)) }
    }

    private fun valuesOf(key: String): List<String> = config.getStringList(SECTION, null, key).toList()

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

    private fun follow(branch: String) {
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
    }

    // All of it is back by now, so what cannot be deleted stays in the trash.
    @OptIn(ExperimentalPathApi::class)
    private fun delete(folder: File) = try {
        folder.toPath().deleteRecursively()
    } catch (exception: IOException) {
        logger.w { "What was set aside could not all be deleted: ${exception::class.simpleName}" }
    }

    // What is in the vault is newer, or what the commit holds. What a link leads to is no part of it.
    private fun putBack() {
        folders.reversed().map { File(vault, it) }.forEach { folder ->
            filesIn(folder).forEach { file ->
                val path = file.relativeTo(folder).invariantSeparatorsPath
                val note = File(vault, path)

                if (!note.exists()) {
                    aside.copy(file, note)
                } else if (!VaultAside.isSame(file, note)) {
                    VaultBeside(git).copy(file, path)
                }
            }
        }
    }

    private fun filesIn(folder: File): List<File> {
        if (!folder.exists()) return emptyList()

        return Files.walk(folder.toPath()).use { places ->
            places.filter { Files.isRegularFile(it, LinkOption.NOFOLLOW_LINKS) }.map { it.toFile() }.toList()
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
        const val IGNORED = "ignored"
        const val PLACE = "place"
    }
}
