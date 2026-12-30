package app.notekea.feature.sync.data

import co.touchlab.kermit.Logger
import java.io.File
import java.io.IOException
import java.nio.file.AccessDeniedException
import java.nio.file.Files
import java.nio.file.LinkOption
import okio.ByteString.Companion.encodeUtf8
import okio.HashingSource
import okio.blackholeSink
import okio.buffer
import okio.source
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectInserter
import org.eclipse.jgit.treewalk.TreeWalk

/**
 * Where a move works without writing over the vault's files, which other programs save meanwhile: what is in the way is
 * taken out before it is read, and a new version enters only where nothing is. A repair, which replaces what it takes
 * out, has a room of another name: what it leaves there when it is killed goes to the trash if its place is taken.
 */
internal class MoveRoom(git: Git, isReplacing: Boolean = false) {
    private val vault: File = git.repository.workTree
    private val logger = Logger.withTag("Sync")
    private val repository = git.repository
    private val beside = VaultBeside(git)
    private val aside = VaultAside(vault)
    private val name = if (isReplacing) REPLACED else TAKEN
    private val folder = File(git.repository.directory, NAME)
    private val fresh = File(folder, FRESH)

    private val repaired by lazy(aside::freeRepairFolder)

    // One of its own for each move, as an earlier one may hold what no program lets go.
    private val taken: File by lazy {
        generateSequence(1) { it + 1 }.map { File(folder, "$name $it") }.first { !it.exists() }
    }

    val freshPath: String = fresh.relativeTo(vault).invariantSeparatorsPath

    val isInUse: Boolean
        get() = folder.exists()

    /** Notes that are nowhere else: not in their place does not mean deleted. */
    val stuck: Set<String>
        get() = takenFolders().flatMap(::pathsIn).filterNotTo(mutableSetOf(), beside::exists)

    fun take(path: String): File {
        val place = File(taken, path)
        Files.createDirectories(place.parentFile.toPath())
        Files.move(File(vault, path).toPath(), place.toPath())
        return place
    }

    fun placeFresh(path: String) {
        val place = File(vault, path).toPath()
        Files.createDirectories(place.parent)
        FreeFile.enter(fresh, place.toFile())
    }

    /** A version that does not enter, as the person's stays in its place. */
    fun setFreshAside(wanted: File) = aside.moveBeside(fresh, wanted)

    /** A version of Git's is kept until the one that replaces it is in, so a disk that fails leaves one of the two. */
    fun letGo(path: String) {
        FreeFile.isDeleted(File(taken, path))
    }

    /**
     * What a move stopped half way had taken out and not let go goes back. What cannot go back waits here, and stops
     * nothing. Only what is empty by then is deleted.
     */
    fun close() {
        takenFolders().forEach { from -> pathsIn(from).forEach { putBackIfItCan(from, it) } }
        fresh.delete()
        folder.walkBottomUp().filter { it.isDirectory }.forEach { it.delete() }
    }

    private fun putBackIfItCan(from: File, path: String) = try {
        putBack(from, path)
    } catch (exception: IOException) {
        logger.w { "A note taken out could not go back: ${exception::class.simpleName}" }
    }

    private fun takenFolders(): List<File> = folder
        .listFiles()
        .orEmpty()
        .filter { it.isDirectory }
        .sorted()

    // Links are not followed: what they lead to is not the vault's.
    private fun pathsIn(from: File): List<String> = Files.walk(from.toPath()).use { places ->
        places
            .filter { !Files.isDirectory(it, LinkOption.NOFOLLOW_LINKS) }
            .map { it.toFile().relativeTo(from).invariantSeparatorsPath }
            .toList()
    }

    fun putBack(path: String) = putBack(taken, path)

    private fun putBack(from: File, path: String) {
        val file = File(from, path)
        val place = File(vault, path)
        val folderNow = generateSequence(place.parentFile) { it.parentFile }.first { it.exists() }

        when {
            // A file has the name of its folder.
            !folderNow.isDirectory -> {
                beside.rename(
                    file,
                    path,
                    File(folderNow.parentFile, place.name).relativeTo(vault).invariantSeparatorsPath
                )
            }

            !beside.exists(path) -> {
                Files.createDirectories(place.parentFile.toPath())
                FreeFile.enter(file, place)
            }

            // Stopped between its two names, it is in both places.
            Files.isSameFile(file.toPath(), place.toPath()) -> {
                delete(file)
            }

            // It may hold Git's marks, or a commit the repair leaves behind.
            from.name.startsWith(REPLACED) -> {
                aside.moveBeside(file, File(repaired, path))
            }

            // Replaced already.
            isCommitted(path, file) -> {
                delete(file)
            }

            else -> {
                beside.move(file, path)
            }
        }
    }

    private fun delete(file: File) {
        if (!FreeFile.isDeleted(file)) throw AccessDeniedException(file.path)
    }

    private fun isCommitted(path: String, file: File): Boolean {
        val head = repository.resolve(Constants.HEAD) ?: return false
        val tree = GitTree.treeOf(repository, head)
        val blob = TreeWalk.forPath(repository, path, tree)?.use { it.getObjectId(0) } ?: return false
        if (!Files.isRegularFile(file.toPath(), LinkOption.NOFOLLOW_LINKS)) return false
        val text = file.inputStream().use { ObjectInserter.Formatter().idFor(Constants.OBJ_BLOB, file.length(), it) }
        return text == blob
    }

    companion object {
        private const val NAME = "notekea-moving"
        private const val TAKEN = "taken"
        const val REPLACED = "replaced"
        private const val FRESH = "fresh"

        /** The bytes as they are, no filter of Git applied. */
        fun textOf(file: File): String {
            val path = file.toPath()

            if (Files.isSymbolicLink(path)) {
                return Files
                    .readSymbolicLink(path)
                    .toString()
                    .encodeUtf8()
                    .sha256()
                    .hex()
            }

            return HashingSource.sha256(file.source()).use { source ->
                source.buffer().readAll(blackholeSink())
                source.hash.hex()
            }
        }
    }
}
