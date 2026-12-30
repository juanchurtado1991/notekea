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

    fun settle(note: RelativePath, choice: ConflictChoice) {
        val copy = ConflictCopies.copyOf(note)

        when (choice) {
            ConflictChoice.MINE -> replace(note, copy)
            ConflictChoice.THEIRS -> Files.move(fileOf(copy).toPath(), aside.freeFile(copy.name).toPath())
            ConflictChoice.BOTH -> VaultBeside(git).rename(copy.value, ConflictCopies.mineOf(note).value)
        }

        // The next one with its name may be of a note that is shared.
        JGitExclude.release(git, listOf(copy.value))
    }

    private fun replace(note: RelativePath, copy: RelativePath) {
        val trashed = aside.freeFile(note.name)
        Files.move(fileOf(note).toPath(), trashed.toPath())

        try {
            FreeFile.enter(fileOf(copy), fileOf(note))
        } catch (exception: IOException) {
            if (!fileOf(note).exists()) FreeFile.enter(trashed, fileOf(note))
            throw exception
        }
    }

    private fun fileOf(path: RelativePath) = File(vault, path.value)
}
