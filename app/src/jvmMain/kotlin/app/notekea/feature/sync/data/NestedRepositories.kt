package app.notekea.feature.sync.data

import co.touchlab.kermit.Logger
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import java.io.File

/** A nested repository would be committed as a gitlink, so its notes would never reach other devices. */
internal object NestedRepositories {
    private val logger = Logger.withTag("Sync")

    fun leaveOut(git: Git, untracked: Set<String>): List<String> {
        val workTree = git.repository.workTree

        // Git lists such a folder by its own path, as the one entry it would commit.
        val nested = untracked.filter { isNested(File(workTree, it)) }
        if (nested.isEmpty()) return emptyList()
        JGitExclude.add(git, nested)
        logger.w { "${nested.size} folder(s) holding a Git repository of their own are not synced" }
        return nested
    }

    fun isNested(folder: File): Boolean = File(folder, Constants.DOT_GIT).exists()
}
