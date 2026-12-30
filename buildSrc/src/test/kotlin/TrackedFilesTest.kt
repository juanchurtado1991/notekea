import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.gradle.api.tasks.Sync
import org.gradle.testfixtures.ProjectBuilder

class TrackedFilesTest {
    private val folder = Files.createTempDirectory("tracked").toFile()
    private val vault = folder.resolve("vault")

    @AfterTest
    fun tearDown() {
        folder.deleteRecursively()
    }

    @Test
    fun `a file Git does not hold is not bundled`() {
        write("Café.md", "Own/Diary.md")
        git("init", "-q")
        git("add", "vault/Café.md")

        assertEquals(listOf("Café.md"), bundled())
    }

    @Test
    fun `a copy of the project without Git bundles every file`() {
        write("Café.md", "Own/Diary.md")

        assertEquals(listOf("Café.md", "Own/Diary.md"), bundled())
    }

    private fun write(vararg names: String) = names.forEach {
        vault.resolve(it).apply { parentFile.mkdirs() }.writeText(it)
    }

    private fun git(vararg arguments: String) {
        assertEquals(0, ProcessBuilder("git", *arguments).directory(folder).start().waitFor())
    }

    private fun bundled(): List<String> {
        val project = ProjectBuilder.builder().withProjectDir(folder).build()
        val task = project.tasks.create("bundle", Sync::class.java) { fromTracked(vault) }

        return task.source.files
            .map { it.relativeTo(vault).invariantSeparatorsPath }
            .sorted()
    }
}
