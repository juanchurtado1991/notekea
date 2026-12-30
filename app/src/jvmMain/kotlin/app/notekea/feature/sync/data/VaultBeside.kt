package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictCopies
import java.io.File
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.LinkOption
import org.eclipse.jgit.api.Git

/**
 * The one place that puts a version of the person's beside its note. One that never left this computer stays so under
 * its new name, and that is written down before anything has the name.
 */
internal class VaultBeside(private val git: Git) {
    private val vault: File = git.repository.workTree

    /** [onPlace] is told the name before the file has it; [isTaken] tells those Git is to write. */
    fun move(
        file: File,
        path: String,
        isTaken: (String) -> Boolean = { false },
        onPlace: (String) -> Unit = {}
    ) {
        placesOf(path).filterNot { isTaken(it) || exists(it) }.first {
            onPlace(it)
            isEntered(file, path, it)
        }
    }

    /** Settled as a note of its own. */
    fun rename(path: String, wanted: String) {
        val file = File(vault, path)
        namesOf(wanted).filterNot(::exists).first { isEntered(file, path, it) }
    }

    /** The one with the same text already there is enough. */
    fun copy(file: File, path: String) {
        val place = placesOf(path).first { !exists(it) || VaultAside.isSame(File(vault, it), file) }
        if (exists(place)) return
        carryPrivacy(path, place)
        Files.copy(file.toPath(), File(vault, place).toPath())
    }

    // The usual name for a conflict, unless something has it.
    private fun placesOf(path: String): Sequence<String> =
        sequenceOf(ConflictCopies.copyOf(RelativePath(path)).value) + othersOf(path)

    fun othersOf(path: String): Sequence<String> = namesOf(ConflictCopies.mineOf(RelativePath(path)).value)

    fun exists(path: String): Boolean = Files.exists(File(vault, path).toPath(), LinkOption.NOFOLLOW_LINKS)

    private fun namesOf(path: String): Sequence<String> =
        FreeFile.names(File(vault, path)).map { it.relativeTo(vault).invariantSeparatorsPath }

    private fun isEntered(file: File, path: String, place: String): Boolean = try {
        carryPrivacy(path, place)
        FreeFile.enter(file, File(vault, place))
        true
    } catch (_: FileAlreadyExistsException) {
        false
    }

    private fun carryPrivacy(path: String, place: String) {
        if (NeverShared(git).has(path)) {
            JGitExclude.keepPrivate(git, listOf(place))
        } else {
            JGitExclude.release(git, listOf(place))
        }
    }
}
