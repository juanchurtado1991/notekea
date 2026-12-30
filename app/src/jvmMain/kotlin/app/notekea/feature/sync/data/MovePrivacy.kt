package app.notekea.feature.sync.data

import java.io.File
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.ObjectId

/**
 * What a move to a commit may not make public: a file the vault's rules leave out where Git is to write, and whatever
 * is left out now and would no longer be with the `.gitignore` the commit brings. Written down before the move starts,
 * as the rules change with it.
 */
internal class MovePrivacy(
    private val git: Git,
    private val after: Map<String, GitFile>,
    private val changed: Set<String>
) {
    private val repository = git.repository
    private val vault: File = repository.workTree
    private val never = NeverShared(git)
    private val rules = IgnoreRules.of(vault, repository)
    private val leftOut = JGitExclude.leftOut(git)
    private val names = VaultNames(vault)

    /** By the name each one has here, which a disk that does not tell capitals apart may spell otherwise. */
    val crossed: Map<String, String> = crossedOf()

    fun begin() {
        JGitExclude.keepPrivate(git, crossed.keys)
        if (changed.any(IgnoreRules::isGitignore)) SeenRules(git).keepUncovered(rules, rulesAfter(), after.keys)
    }

    // From now on Git knows them as shared.
    fun end() = JGitExclude.release(git, crossed.keys)

    private fun crossedOf(): Map<String, String> {
        val index = repository.readDirCache()

        return changed
            .filter { it in after && it !in leftOut }
            .mapNotNull { path ->
                val entry = index.getEntry(path)
                val here = if (VaultBeside(git).exists(path)) names.nameOf(path) else path
                val isUnseen = entry != null && (entry.isAssumeValid || entry.isSkipWorkTree)
                val isLeftOut = entry == null && (isPrivate(path) || isPrivate(here))
                (path to here).takeIf { isUnseen || isLeftOut }
            }.toMap()
    }

    private fun isPrivate(path: String): Boolean = never.has(path) || rules.isIgnored(path)

    private fun rulesAfter() = IgnoreRules(repository) { path ->
        if (path in changed) after[path]?.let { textOf(it.blob) } else fileOf(path)
    }

    private fun fileOf(path: String) = File(vault, path).takeIf { it.isFile }?.inputStream()

    private fun textOf(blob: ObjectId) = repository.open(blob).bytes.inputStream()
}
