package app.notekea.feature.sync.data

import java.io.File

/** Kept on disk, so a failed commit or closing app never loses it. */
internal object LeftOutNotice {
    private const val NAME = "notekea-left-out"
    private const val NEW_LINE = "\n"

    @Synchronized
    fun add(gitDir: File, paths: List<String>) = write(gitDir, waiting(gitDir = gitDir) + paths)

    @Synchronized
    fun waiting(gitDir: File): List<String> = File(gitDir, NAME)
        .takeIf { it.isFile }
        ?.readLines()
        .orEmpty()
        .filter { it.isNotBlank() }
        .distinct()

    @Synchronized
    fun told(gitDir: File, paths: List<String>) = write(gitDir, waiting(gitDir = gitDir) - paths.toSet())

    private fun write(gitDir: File, paths: List<String>) {
        val file = File(gitDir, NAME)

        if (paths.isEmpty()) {
            file.delete()
        } else {
            file.writeText(paths.distinct().joinToString(NEW_LINE, postfix = NEW_LINE))
        }
    }
}
