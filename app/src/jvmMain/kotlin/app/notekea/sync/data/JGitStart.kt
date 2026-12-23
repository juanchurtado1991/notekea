package app.notekea.sync.data

import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.ConflictCopies
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.ResetCommand
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId
import java.io.File

/**
 * Where a vault stands while another remote is tried: its [address], and its branch and commit before the notes of the
 * other are brought in. Kept in the vault's own Git settings, so an attempt cut short by the app closing is taken back
 * the next time.
 */
internal class JGitStart(private val git: Git) {
    private val repository = git.repository
    private val vault: File = repository.workTree
    private val aside = VaultAside(vault)
    private val config = repository.config

    /** Whether an attempt began and did not [end]. */
    val isOpen: Boolean
        get() = config.getBoolean(SECTION, OPEN, false)

    /** The remote the vault synced with; null for none. */
    val address: String?
        get() = config.getString(SECTION, null, ADDRESS)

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

    fun end() {
        config.unsetSection(SECTION, null)
        config.save()
    }

    /**
     * The branch, its commits and the files as they were, and on them what was written since. A note that the remote had
     * changed too goes back as it was, with what was written on the remote's version in its conflict copy.
     */
    fun goBack() {
        val branch = config.getString(SECTION, null, BRANCH) ?: return
        val commit = config.getString(SECTION, null, COMMIT)?.let { ObjectId.fromString(it) } ?: return
        val brought = repository.resolve(Constants.HEAD) ?: return
        if (brought == commit && repository.branch == branch) return

        val theirs = JGitPending.between(git, brought, commit)
        val status = git.status().call()
        val written = status.modified + status.changed + status.added + status.untracked
        val deleted = status.missing + status.removed

        val folder = aside.freeFolder(FOLDER)
        aside.keep(written, folder)
        reset(branch, commit)

        (deleted - theirs).forEach { File(vault, it).delete() }

        written.filter { File(folder, it).isFile }.forEach { path ->
            aside.copy(File(folder, path), placeOf(path, path in theirs))
        }

        folder.deleteRecursively()
    }

    private fun reset(branch: String, commit: ObjectId) {
        if (repository.branch != branch) {
            git
                .branchRename()
                .setOldName(repository.branch)
                .setNewName(branch)
                .call()
        }

        git
            .reset()
            .setMode(ResetCommand.ResetType.HARD)
            .setRef(commit.name)
            .call()
    }

    private fun placeOf(path: String, isTheirs: Boolean): File {
        val note = File(vault, path)
        val isClash = isTheirs && note.exists()
        if (!isClash) return note

        val copy = ConflictCopies.copyOf(RelativePath(path))
        return FreeFile.beside(File(vault, copy.value))
    }

    private companion object {
        const val FOLDER = "Sync not connected"
        const val SECTION = "notekea-connecting"
        const val OPEN = "open"
        const val ADDRESS = "address"
        const val BRANCH = "branch"
        const val COMMIT = "commit"
    }
}
