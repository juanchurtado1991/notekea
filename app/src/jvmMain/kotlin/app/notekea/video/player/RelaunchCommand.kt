package app.notekea.video.player

/**
 * The command that starts Notekea again as this process was started: an installed program (its own launcher) runs
 * itself; a `java` process runs `java` with its options and either its jar (`java -jar`) or its class path and main
 * class (development).
 */
internal object RelaunchCommand {
    private val JAVA_NAMES = setOf("java", "java.exe")
    private const val JAR = ".jar"

    fun of(
        current: String,
        javaCommand: String,
        classPath: String,
        jvmOptions: List<String>
    ): List<String> {
        val program = current
            .substringAfterLast(delimiter = '/')
            .substringAfterLast(delimiter = '\\')

        if (program !in JAVA_NAMES) return listOf(current)

        val main = javaCommand.substringBefore(delimiter = ' ')
        val options = jvmOptions.filterNot { it.startsWith(prefix = "-agentlib") }

        val start = if (main.endsWith(suffix = JAR)) {
            listOf("-jar", main)
        } else {
            listOf("-cp", classPath, main)
        }

        return listOf(current) + options + start
    }
}
