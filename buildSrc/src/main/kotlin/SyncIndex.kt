import org.gradle.api.tasks.Sync

/** A jar cannot list a folder, hence an `index.txt` of the files. */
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
