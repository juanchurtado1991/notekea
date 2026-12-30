package app.notekea.feature.sync.data

import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption
import okio.ByteString.Companion.encodeUtf8
import okio.HashingSource
import okio.blackholeSink
import okio.buffer
import okio.source
import org.eclipse.jgit.api.Git

/**
 * Where a move works without writing over the vault's files, which other programs save meanwhile: what is in the way is
 * taken out before it is read, and a new version enters only where nothing is.
 */
internal class MoveRoom(git: Git) {
    private val vault: File = git.repository.workTree
    private val beside = VaultBeside(git)
    private val folder = File(git.repository.directory, NAME)
    private val taken = File(folder, TAKEN)
    private val fresh = File(folder, FRESH)

    val freshPath: String = fresh.relativeTo(vault).invariantSeparatorsPath

    val isInUse: Boolean
        get() = folder.exists()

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

    /** What a move stopped half way had taken out and not let go goes back. Only what is empty by then is deleted. */
    fun close() {
        if (taken.exists()) takenPaths().forEach(::putBack)
        fresh.delete()
        folder.walkBottomUp().filter { it.isDirectory }.forEach { it.delete() }
    }

    // Links are not followed: what they lead to is not the vault's.
    private fun takenPaths(): List<String> = Files.walk(taken.toPath()).use { places ->
        places
            .filter { !Files.isDirectory(it, LinkOption.NOFOLLOW_LINKS) }
            .map { it.toFile().relativeTo(taken).invariantSeparatorsPath }
            .toList()
    }

    fun putBack(path: String) {
        val file = File(taken, path)
        val place = File(vault, path)
        Files.createDirectories(place.parentFile.toPath())

        if (!beside.exists(path)) return FreeFile.enter(file, place)

        // Stopped between its two names, it is in both places.
        if (Files.isSameFile(file.toPath(), place.toPath())) {
            Files.delete(file.toPath())
        } else {
            beside.move(file, path)
        }
    }

    companion object {
        private const val NAME = "notekea-moving"
        private const val TAKEN = "taken"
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
