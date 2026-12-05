import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.TaskAction

/**
 * Fails when a test-only library is on the classpath Notekea ships. kotlinx-coroutines-test, listed by the video
 * player's library among its runtime dependencies, replaced Swing's main dispatcher in the uber jar.
 */
abstract class CheckShippedLibrariesTask : DefaultTask() {
    @get:InputFiles
    abstract val classpath: ConfigurableFileCollection

    @TaskAction
    fun check() {
        val shipped = classpath.files.map { it.name }.filter { name ->
            TEST_LIBRARIES.any { name.startsWith(prefix = it) }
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
