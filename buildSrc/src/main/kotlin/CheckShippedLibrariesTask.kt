import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.TaskAction

/** The video player's library lists kotlinx-coroutines-test at runtime, which would replace Swing's main dispatcher. */
abstract class CheckShippedLibrariesTask : DefaultTask() {
    @get:InputFiles
    abstract val classpath: ConfigurableFileCollection

    @TaskAction
    fun check() {
        val shipped = classpath.files.map { it.name }.filter { name ->
            TEST_LIBRARIES.any { name.startsWith(it) }
        }
        if (shipped.isNotEmpty()) {
            throw GradleException(
                "Test-only libraries would ship with the app: ${shipped.joinToString()}. " +
                    "Exclude them from the dependency that brings them."
            )
        }
    }

    private companion object {
        val TEST_LIBRARIES = listOf("kotlinx-coroutines-test", "junit")
    }
}
