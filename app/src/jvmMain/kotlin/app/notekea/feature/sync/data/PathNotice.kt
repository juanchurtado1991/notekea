package app.notekea.feature.sync.data

import java.io.File

/** Files the person is to be told of. Kept on disk, so a failed commit or closing app never loses it. */
internal enum class PathNotice(private val file: String) {
    TOO_LARGE("notekea-left-out"),
    KEPT_HERE("notekea-kept-here"),
    UNREAD("notekea-unread");

    @Synchronized
    fun add(gitDir: File, paths: Collection<String>) = write(gitDir, waiting(gitDir) + paths)

    @Synchronized
    fun waiting(gitDir: File): List<String> = File(gitDir, file)
        .takeIf { it.isFile }
        ?.readLines()
        .orEmpty()
        .filter { it.isNotBlank() }
        .distinct()

    @Synchronized
    fun told(gitDir: File, paths: Collection<String>) = write(gitDir, waiting(gitDir) - paths.toSet())

    @Synchronized
    fun replace(gitDir: File, paths: Collection<String>) = write(gitDir, paths)

    private fun write(gitDir: File, paths: Collection<String>) {
        val notice = File(gitDir, file)

        if (paths.isEmpty()) {
            notice.delete()
        } else {
            notice.writeText(paths.map(::lineOf).distinct().joinToString(NEW_LINE, postfix = NEW_LINE))
        }
    }

    private fun lineOf(path: String): String = path.replace(NEW_LINE, SPACE)

    private companion object {
        const val SPACE = " "
        const val NEW_LINE = "\n"
    }
}
