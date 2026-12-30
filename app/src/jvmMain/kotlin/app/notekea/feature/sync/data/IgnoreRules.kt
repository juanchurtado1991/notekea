package app.notekea.feature.sync.data

import java.io.File
import java.io.InputStream
import org.eclipse.jgit.ignore.IgnoreNode
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.util.SystemReader

/** What Git leaves out, also of paths with nothing in them yet and by the `.gitignore` files of another commit. */
internal class IgnoreRules(
    private val repository: Repository,
    private val gitignoreOf: (path: String) -> InputStream?
) {
    private val reader = IgnoreReader(repository)
    private val folders = mutableMapOf<String, Boolean>()
    private val nodes = mutableMapOf<String, IgnoreNode>()
    private val everywhere: List<IgnoreNode> by lazy {
        listOfNotNull(File(repository.commonDirectory, Constants.INFO_EXCLUDE), personsFile())
            .filter { it.isFile }
            .map { nodeOf(it.inputStream()) }
    }

    fun isIgnored(path: String, isFolder: Boolean = false): Boolean {
        val folder = folderOf(path)
        if (folder.isNotEmpty() && isFolderIgnored(folder)) return true

        // The nearest file has the last word.
        val near = generateSequence(folder) { if (it.isEmpty()) null else folderOf(it) }.map {
            reader.isIgnored(nodeIn(it), path.removePrefix(it).removePrefix(SEPARATOR), isFolder)
        }

        val far = everywhere.asSequence().map { reader.isIgnored(it, path, isFolder) }
        return (near + far).firstNotNullOfOrNull { it } ?: false
    }

    private fun isFolderIgnored(folder: String): Boolean =
        folders[folder] ?: isIgnored(folder, isFolder = true).also { folders[folder] = it }

    private fun nodeIn(folder: String): IgnoreNode = nodes.getOrPut(folder) {
        val path = if (folder.isEmpty()) NAME else folder + SEPARATOR + NAME
        gitignoreOf(path)?.let(::nodeOf) ?: IgnoreNode()
    }

    private fun nodeOf(rules: InputStream): IgnoreNode = reader.nodeOf(rules.use(InputStream::readBytes))

    private fun folderOf(path: String): String = path.substringBeforeLast(SEPARATOR, "")

    private fun personsFile(): File? {
        val files = repository.fs
        return repository.config.getPath(CORE, null, EXCLUDES, files, null, null)?.toFile()
            ?: SystemReader
                .getInstance()
                .getXdgConfigDirectory(files)
                ?.resolve(DEFAULT)
                ?.toFile()
    }

    companion object {
        const val NAME: String = Constants.DOT_GIT_IGNORE
        private const val SEPARATOR = "/"
        private const val CORE = "core"
        private const val EXCLUDES = "excludesfile"
        private const val DEFAULT = "git/ignore"

        fun of(vault: File, repository: Repository) = IgnoreRules(repository) { path ->
            File(vault, path).takeIf { it.isFile }?.inputStream()
        }

        fun isGitignore(path: String): Boolean = path.substringAfterLast(SEPARATOR) == NAME
    }
}
