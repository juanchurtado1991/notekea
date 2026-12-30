import org.gradle.testfixtures.ProjectBuilder
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.gradle.api.GradleException

class LicensesTaskTest {
    private val folder = Files.createTempDirectory("licenses").toFile()

    @AfterTest
    fun tearDown() {
        folder.deleteRecursively()
    }

    @Test
    fun `a library with no known licence fails the build and is named`() {
        val failure = assertFailsWith<GradleException> { written(library("org.new:thing", emptyList())) }

        assertContains(failure.message.orEmpty(), "org.new:thing:1.0 (its POM names no licence)")
    }

    @Test
    fun `a licence whose text is not in the jar fails the build`() {
        val failure = assertFailsWith<GradleException> { written(library("org.new:thing", listOf("MIT License"))) }

        assertContains(failure.message.orEmpty(), "org.new:thing:1.0 (MIT License)")
    }

    @Test
    fun `a notice alone is not the licence of a library`() {
        val notices = mapOf("META-INF/NOTICE" to "Made by New", "META-INF/THIRD-PARTY.txt" to "It uses c")

        val failure = assertFailsWith<GradleException> {
            written(library("org.new:thing", listOf("MIT License"), notices))
        }

        assertContains(failure.message.orEmpty(), "org.new:thing:1.0 (MIT License)")
    }

    @Test
    fun `a text kept for a library that no longer ships fails the build`() {
        storeText("org.gone", "MIT, copyright Gone")

        val failure = assertFailsWith<GradleException> { written(library("org.a:a", listOf(APACHE))) }

        assertContains(failure.message.orEmpty(), "org.gone.txt")
    }

    @Test
    fun `an Apache library needs no text of its own`() {
        assertContains(written(library("org.a:a", listOf(APACHE))), "- org.a:a 1.0: $APACHE")
    }

    @Test
    fun `the texts of a jar and the one kept for its group are written`() {
        storeText("org.b", "MIT, copyright B")
        val jar = mapOf(
            "META-INF/LICENSE.txt" to "Text of the jar",
            "META-INF/third-party/c/SOURCE.txt" to "Source of c",
            "org/b/License.class" to "not a text"
        )

        val text = written(library("org.b:b", listOf("MIT"), jar))

        assertContains(text, "MIT, copyright B")
        assertContains(text, "Text of the jar")
        assertContains(text, "Source of c")
        assertEquals(false, "not a text" in text)
    }

    @Test
    fun `a text two libraries share is written once under both names`() {
        val text = written(
            library("org.b:one", listOf("BSD"), mapOf("LICENSE" to "Shared  text")),
            library("org.b:two", listOf("BSD"), mapOf("LICENSE" to "Shared\ntext"))
        )

        assertContains(text, "org.b:one, org.b:two")
        assertEquals(1, Regex("Shared\\s+text").findAll(text).count())
    }

    @Test
    fun `Notekea's own notice, its licence, what it bundles and what it downloads are written`() {
        val text = written()

        listOf("Notekea's notice", "Apache text", "A font's licence", "What is downloaded").forEach {
            assertContains(text, it)
        }
    }

    private fun written(vararg shipped: ShippedLibrary): String {
        val project = ProjectBuilder.builder().withProjectDir(folder).build()
        val output = File(folder, "LICENSES.txt")

        project.tasks
            .register("licenses", LicensesTask::class.java) {
                libraries.set(shipped.toList())
                license.set(file("LICENSE", "Apache text"))
                notice.set(file("NOTICE", "Notekea's notice"))
                file("texts/bundled/Font.txt", "A font's licence")
                file("texts/downloaded.txt", "What is downloaded")
                writtenTexts.set(File(folder, "texts"))
                file.set(output)
            }.get()
            .write()

        return output.readText()
    }

    private fun library(
        module: String,
        licenses: List<String>,
        entries: Map<String, String> = emptyMap()
    ): ShippedLibrary {
        val (group, name) = module.split(":")
        return ShippedLibrary(group, name, "1.0", licenses, listOf(jar(name, entries)))
    }

    private fun jar(name: String, entries: Map<String, String>): File = File(folder, "$name.jar").also { jar ->
        ZipOutputStream(jar.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("META-INF/MANIFEST.MF"))
            entries.forEach { (path, text) ->
                zip.putNextEntry(ZipEntry(path))
                zip.write(text.toByteArray())
            }
        }
    }

    private fun storeText(group: String, text: String) = file("texts/libraries/$group.txt", text)

    private fun file(path: String, text: String): File = File(folder, path).also {
        it.parentFile.mkdirs()
        it.writeText(text)
    }

    private companion object {
        const val APACHE = "Apache-2.0, https://www.apache.org/licenses/LICENSE-2.0.txt"
    }
}
