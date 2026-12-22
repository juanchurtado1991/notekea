import org.gradle.api.tasks.Sync

/** Writes an `index.txt` of the files copied beside them, once they are: a jar cannot list a folder. */
fun Sync.writeIndex() {
    doLast {
        val root = destinationDir

        val files = root
            .walkTopDown()
            .filter { it.isFile }
            .map { it.relativeTo(root).invariantSeparatorsPath }
            .filter { it != INDEX }
            .sorted()

        root.resolve(INDEX).writeText(files.joinToString(separator = "\n", postfix = "\n"))
    }
}

private const val INDEX = "index.txt"
