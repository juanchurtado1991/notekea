package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictChoice
import app.notekea.feature.sync.domain.ConflictCopies
import java.io.File
import java.io.IOException
import java.nio.file.Files
import org.eclipse.jgit.api.Git

/** The version that is not kept goes to the trash as the file it is, with whatever is saved in it until then. */
internal class ConflictSettling(private val git: Git) {
    private val vault: File = git.repository.workTree
    private val aside = VaultAside(vault)
    private val room = MoveRoom(git)

    fun settle(note: RelativePath, choice: ConflictChoice) {
        val copy = ConflictCopies.copyOf(note)

        try {
            when (choice) {
                ConflictChoice.MINE -> replace(note, room.take(copy.value))
                ConflictChoice.THEIRS -> Files.move(fileOf(copy).toPath(), aside.freeFile(copy.name).toPath())
                ConflictChoice.BOTH -> keepBoth(note, copy)
            }
        } finally {
            room.close()
        }

        // The next one with its name may be of a note that is shared.
        if (!fileOf(copy).exists()) JGitExclude.release(git, listOf(copy.value))
    }

    private fun keepBoth(note: RelativePath, copy: RelativePath) =
        VaultBeside(git).rename(room.take(copy.value), copy.value, ConflictCopies.mineOf(note).value)

    private fun replace(note: RelativePath, version: File) {
        val trashed = aside.freeFile(note.name)
        Files.move(fileOf(note).toPath(), trashed.toPath())

        try {
            FreeFile.enter(version, fileOf(note))
        } catch (exception: IOException) {
            if (!fileOf(note).exists()) FreeFile.enter(trashed, fileOf(note))
            throw exception
        }
    }

    private fun fileOf(path: RelativePath) = File(vault, path.value)
}
