package app.notekea.feature.sync.data

import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.ObjectId

/**
 * What a move to a commit may not make public: a file the vault's rules leave out where Git is to write, and whatever
 * is left out now and would no longer be with the `.gitignore` the commit brings. Written down before the move starts,
 * as the rules change with it.
 */
internal class MovePrivacy(private val git: Git, private val after: Map<String, GitFile>, changed: Set<String>) {
    private val repository = git.repository
    private val vault: File = repository.workTree
    private val never = NeverShared(git)
    private val rules = IgnoreRules.of(vault, repository)
    private val leftOut = JGitExclude.leftOut(git)
    private val names = VaultNames(vault)

    /** By the name each one has here, which a disk that does not tell capitals apart may spell otherwise. */
    val crossed: Map<String, String> = crossedOf(changed)

    private val uncovered by lazy {
        if (changed.any(IgnoreRules::isGitignore)) uncovered(changed) else emptyList()
    }

    fun begin() {
        JGitExclude.keepPrivate(git, crossed.keys + uncovered)
        PathNotice.KEPT_HERE.add(repository.directory, uncovered)
    }

    // From now on Git knows them as shared.
    fun end() = JGitExclude.release(git, crossed.keys)

    private fun crossedOf(changed: Set<String>): Map<String, String> {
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

    private fun uncovered(changed: Set<String>): List<String> {
        val next = IgnoreRules(repository) { path ->
            if (path in changed) after[path]?.let { textOf(it.blob) } else fileOf(path)
        }

        return ignoredIn(vault)
            .filter { file ->
                val path = pathOf(file)
                path !in after && !never.has(path) && path !in leftOut && isUncovered(file, next)
            }.map(::pathOf)
    }

    private fun isUncovered(file: File, next: IgnoreRules): Boolean = when {
        next.isIgnored(pathOf(file), isFolder(file)) -> false
        isFolder(file) -> childrenOf(file).any { isUncovered(it, next) }
        else -> true
    }

    private fun ignoredIn(folder: File): List<File> = childrenOf(folder).flatMap {
        when {
            rules.isIgnored(pathOf(it), isFolder(it)) -> listOf(it)
            isFolder(it) -> ignoredIn(it)
            else -> emptyList()
        }
    }

    private fun childrenOf(folder: File): List<File> {
        val children = folder.listFiles() ?: throw FolderUnreadable(pathOf(folder))
        return children.filter { it.name != Constants.DOT_GIT }
    }

    private fun isFolder(file: File): Boolean = Files.isDirectory(file.toPath(), LinkOption.NOFOLLOW_LINKS)

    private fun fileOf(path: String) = File(vault, path).takeIf { it.isFile }?.inputStream()

    private fun textOf(blob: ObjectId) = repository.open(blob).bytes.inputStream()

    private fun pathOf(file: File): String = file.relativeTo(vault).invariantSeparatorsPath
}
