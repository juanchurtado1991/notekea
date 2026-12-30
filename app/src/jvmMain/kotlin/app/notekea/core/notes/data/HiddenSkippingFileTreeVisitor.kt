package app.notekea.core.notes.data

import io.methvin.watcher.visitor.FileTreeVisitor
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

/** Hidden folders are never watched: on Linux each costs an inotify watch, and .git holds hundreds. */
class HiddenSkippingFileTreeVisitor : FileTreeVisitor {
    // Only names below the vault are checked: the vault folder itself may start with a dot.
    @Volatile
    private var vault: Path? = null

    override fun recursiveVisitFiles(
        file: Path,
        onDirectory: FileTreeVisitor.Callback,
        onFile: FileTreeVisitor.Callback
    ) {
        val root = vault ?: file.also { vault = it }

        val isInHidden = isHiddenBelow(root, file)

        if (isInHidden) return

        Files.walkFileTree(
            file,
            object : SimpleFileVisitor<Path>() {
                override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult {
                    if (dir != file && isHidden(dir)) return FileVisitResult.SKIP_SUBTREE
                    onDirectory.call(dir)
                    return FileVisitResult.CONTINUE
                }

                override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                    if (!isHidden(file)) onFile.call(file)
                    return FileVisitResult.CONTINUE
                }

                override fun visitFileFailed(file: Path, exc: IOException): FileVisitResult = FileVisitResult.CONTINUE
            }
        )
    }

    private fun isHiddenBelow(root: Path, path: Path): Boolean {
        if (path == root) return false
        if (!path.startsWith(root)) return isHidden(path)

        return root
            .relativize(path)
            .any { isHidden(it) }
    }

    private fun isHidden(path: Path): Boolean = path
        .fileName
        ?.toString()
        ?.startsWith(prefix = HIDDEN_PREFIX) == true

    companion object {
        private const val HIDDEN_PREFIX = "."
    }
}
