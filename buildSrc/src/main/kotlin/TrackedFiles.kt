import java.io.File
import org.gradle.api.Project
import org.gradle.api.tasks.Sync

/** Bundles of [folder] only what Git holds: what a person wrote there while trying the app is theirs. */
fun Sync.fromTracked(folder: File) {
    val untracked = project.untrackedIn(folder)
    from(folder) { exclude { it.file in untracked } }
}

private fun Project.untrackedIn(folder: File): Set<File> {
    // A copy of the project without Git, as the ones sent to another computer to build there.
    if (!rootDir.resolve(GIT).exists()) return emptySet()

    val process = ProcessBuilder(GIT_LIST).directory(folder).redirectError(ProcessBuilder.Redirect.INHERIT).start()
    val names = process.inputStream.readBytes().decodeToString()
    check(process.waitFor() == 0) { "Git could not tell which files of $folder it holds" }

    return names
        .split(NAME_END)
        .filter { it.isNotEmpty() }
        .map(folder::resolve)
        .toSet()
}

private const val GIT = ".git"
private const val NAME_END = '\u0000'
private val GIT_LIST = listOf("git", "ls-files", "--others", "-z")
