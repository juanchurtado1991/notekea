package app.notekea.sync.data

import app.notekea.core.domain.files.FileLimits
import co.touchlab.kermit.Logger
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.dircache.DirCache
import org.eclipse.jgit.dircache.DirCacheEntry
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import org.eclipse.jgit.lib.ObjectInserter
import org.eclipse.jgit.treewalk.TreeWalk
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Files no Git host takes (GitHub refuses any over [FileLimits.MAX_SYNCED_BYTES]): once committed, every push would be
 * refused. One stays whole in the vault and out of its commits, where its last version that fitted stays, and waits in
 * [LeftOutNotice] for the person to be told. Which they are is worked out each time from their size on the disk
 * ([hold]), and whatever has Git write the vault does it with them out of its way ([keptAside]).
 */
internal object LargeFiles {
    private const val ASIDE = "notekea-large"
    private const val UNKNOWN = 0
    private const val NOT_HELD = "The files too large to sync could not be left out"
    private val logger = Logger.withTag("Sync")

    /**
     * Leaves out of [git] the files among [changed] that are over [maxBytes] and were not yet; their paths. One the
     * remote already holds that large stays: its host takes it, and leaving it out would delete it everywhere.
     */
    fun leaveOut(git: Git, changed: Set<String>, maxBytes: Long = FileLimits.MAX_SYNCED_BYTES): List<String> {
        val new = changed - JGitExclude.leftOut(git).toSet()
        val over = new.filter { isOver(File(git.repository.workTree, it), maxBytes) }
        val large = over - takenByRemote(git, over, maxBytes)
        if (large.isEmpty()) return emptyList()

        JGitExclude.add(git, large)
        LeftOutNotice.add(git.repository.directory, large)
        logger.w { "Left out of sync, over the size a Git host takes: ${large.size} file(s)" }
        return large
    }

    fun isOver(file: File, maxBytes: Long = FileLimits.MAX_SYNCED_BYTES): Boolean =
        file.length() > maxBytes && !Files.isSymbolicLink(file.toPath())

    /**
     * Has the index hold each large file as the last commit does, and taken for unchanged, or not at all; whatever
     * another Git did to it. Those of [earlier] that are large no longer are read again. The large files of the vault.
     */
    fun hold(git: Git, earlier: Set<String> = JGitExclude.leftOut(git).toSet()): Set<String> {
        val repository = git.repository
        val last = entriesOf(lastCommitted(git))

        // The disk is asked for each committed name too: on macOS and Windows one renamed only in case still answers.
        val committed = last.map { it.pathString }.filter { isOver(File(repository.workTree, it)) }
        val over = (committed + onDisk(git)).distinct().sorted()
        val large = over.toSet() - takenByRemote(git, over, FileLimits.MAX_SYNCED_BYTES)
        val held = last.filter { it.pathString in large }

        val now = entriesOf(repository.readDirCache())
        val isReleased = now.any { it.isAssumeValid && it.pathString in earlier - large }
        val inPlace = now.filter { it.pathString in large }
        val isHeld = inPlace.all { it.isAssumeValid } && inPlace.map(::contentOf) == held.map(::contentOf)
        if (isHeld && !isReleased) return large

        val index = repository.lockDirCache()

        try {
            val others = entriesOf(index).filter { it.pathString !in large }

            // The large file's size is written beside the content of the last version: with none, Git reads the file.
            others.filter { it.isAssumeValid && it.pathString in earlier }.forEach {
                it.isAssumeValid = false
                it.setLength(UNKNOWN)
            }

            held.forEach { it.isAssumeValid = true }

            val builder = index.builder()
            (others + held).forEach(builder::add)
            check(builder.commit()) { NOT_HELD }
        } finally {
            index.unlock()
        }

        return large
    }

    /**
     * Runs [write], which has Git write the vault, with the large files out of it and their last versions that fitted
     * in their places. Each then goes back to its own, or beside what Git wrote there ([putBack]).
     */
    fun <T> keptAside(git: Git, write: (large: Set<String>) -> T): T {
        val large = hold(git)
        if (large.isEmpty()) return write(large)
        val before = git.repository.resolve(Constants.HEAD)

        return try {
            setAside(git, large)
            write(large)
        } finally {
            putBack(git, before)
            hold(git, large)
        }
    }

    fun isAside(git: Git, path: String): Boolean = File(asideOf(git), path).exists()

    private fun setAside(git: Git, large: Set<String>) {
        val vault = git.repository.workTree
        val files = large.map { File(vault, it) }.filter { it.exists() }

        files.forEach {
            val place = File(asideOf(git), it.relativeTo(vault).path)
            place.parentFile.mkdirs()
            Files.move(it.toPath(), place.toPath())
        }

        // A folder left empty would stand in the way of a file of its name.
        files.forEach { file ->
            generateSequence(file.parentFile) { it.parentFile }.takeWhile { it != vault && it.delete() }.count()
        }

        hold(git, large)
        val fitted = entriesOf(git.repository.readDirCache()).map { it.pathString }.filter { it in large }
        if (fitted.isNotEmpty()) git.checkout().addPaths(fitted).call()
    }

    /**
     * Puts back what [keptAside] set aside, also when the app closed there: in its place if nothing is there but the
     * version the commit [before] has, beside it as a conflict's copy if something is.
     */
    fun putBack(git: Git, before: ObjectId?) {
        val aside = asideOf(git)
        if (!aside.exists()) return

        // In order, "Film (conflict).mp4" goes before a "Film.mp4" that may need its name.
        aside.walkTopDown().filter { it.isFile }.sorted().toList().forEach {
            val place = placeOf(git, it.relativeTo(aside).invariantSeparatorsPath, before)
            place.parentFile.mkdirs()
            Files.move(it.toPath(), place.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }

        aside.deleteRecursively()
    }

    private fun placeOf(git: Git, path: String, before: ObjectId?): File {
        val vault = git.repository.workTree
        val place = File(vault, path)
        val nearest = nearestTo(place)

        // A file may have taken the name of its folder.
        val wanted = if (nearest.isDirectory) place else File(nearest.parentFile, place.name)
        val isFree = !wanted.exists() || (wanted == place && isAsIn(git, path, before))
        return if (isFree) wanted else VaultAside(vault).freeCopyOf(wanted)
    }

    // The folder of [file], or what is there of its path.
    private fun nearestTo(file: File): File = generateSequence(file.parentFile) { it.parentFile }.first { it.exists() }

    private fun isAsIn(git: Git, path: String, commit: ObjectId?): Boolean {
        val file = File(git.repository.workTree, path)
        if (commit == null || file.length() != sizesIn(git, commit.name, listOf(path))[path]) return false
        val content = file.inputStream().use {
            ObjectInserter.Formatter().idFor(Constants.OBJ_BLOB, file.length(), it)
        }

        return content == git.repository.resolve("${commit.name}:$path")
    }

    /**
     * Of the committed files [missing] from the vault, those that may be one that [appeared] too large to sync,
     * renamed: they come back, or the other devices would lose them and get nothing. One whose content is staged under
     * another name was moved.
     */
    fun bringBackRenamed(git: Git, appeared: List<String>, missing: Set<String>) {
        val extensions = appeared.map { File(it).extension }.toSet()
        val staged = entriesOf(git.repository.readDirCache()).map { it.objectId }.toSet()

        val gone = entriesOf(lastCommitted(git))
            .filter { it.pathString in missing && it.objectId !in staged }
            .map { it.pathString }
            .filter { File(it).extension in extensions && nearestTo(File(git.repository.workTree, it)).isDirectory }

        if (gone.isEmpty()) return

        git
            .checkout()
            .setStartPoint(Constants.HEAD)
            .addPaths(gone)
            .call()
    }

    // Where Git never looks: not in the vault, on its disk.
    private fun asideOf(git: Git): File = File(git.repository.directory, ASIDE)

    private fun onDisk(git: Git): List<String> {
        val vault = git.repository.workTree

        return vault
            .walkTopDown()
            .onEnter { it == vault || !isOutside(it) }
            .filter { it.isFile && isOver(it) }
            .map { it.relativeTo(vault).invariantSeparatorsPath }
            .toList()
    }

    private fun isOutside(folder: File): Boolean {
        val isOfGit = folder.name == Constants.DOT_GIT || NestedRepositories.isNested(folder)
        return isOfGit || folder.name == VaultAside.TRASH || Files.isSymbolicLink(folder.toPath())
    }

    private fun lastCommitted(git: Git): DirCache {
        val tree = git.repository.resolve("${Constants.HEAD}^{tree}") ?: return DirCache.newInCore()
        return git.repository.newObjectReader().use { DirCache.read(it, tree) }
    }

    private fun entriesOf(index: DirCache): List<DirCacheEntry> = List(index.entryCount) { index.getEntry(it) }

    private fun contentOf(entry: DirCacheEntry): Pair<String, ObjectId> = entry.pathString to entry.objectId

    // The paths the remote's branch, as last fetched, holds over the limit: a host that took them takes them again.
    private fun takenByRemote(git: Git, paths: List<String>, maxBytes: Long): Set<String> =
        sizesIn(git, "${JGitBranches.REMOTE_REFS}${git.repository.branch}", paths).filterValues { it > maxBytes }.keys

    /** The size of each of [paths] that [commit] holds. */
    private fun sizesIn(git: Git, commit: String, paths: List<String>): Map<String, Long> {
        val repository = git.repository
        val tree = repository.resolve("$commit^{tree}") ?: return emptyMap()

        return repository.newObjectReader().use { reader ->
            paths
                .mapNotNull { path ->
                    TreeWalk
                        .forPath(reader, path, tree)
                        ?.use { path to reader.getObjectSize(it.getObjectId(0), Constants.OBJ_BLOB) }
                }.toMap()
        }
    }
}
