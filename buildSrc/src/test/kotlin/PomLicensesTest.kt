import org.gradle.api.GradleException
import org.gradle.testfixtures.ProjectBuilder
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PomLicensesTest {
    private val folder = Files.createTempDirectory("poms").toFile()

    private val licenses = PomLicenses(
        ProjectBuilder.builder().withProjectDir(File(folder, "project").apply { mkdirs() }).build().also { project ->
            project.repositories.maven { url = File(folder, REPOSITORY).toURI() }
        }
    )

    @AfterTest
    fun tearDown() {
        folder.deleteRecursively()
    }

    @Test
    fun `the licence is the one the POM names`() {
        publish("thing", MIT)

        assertEquals(listOf("MIT, https://mit.example"), licenses.of(GROUP, "thing", VERSION))
    }

    @Test
    fun `a POM that names none has the licence of its parent`() {
        publish("thing", parentNamed("parent"))
        publish("parent", MIT)

        assertEquals(listOf("MIT, https://mit.example"), licenses.of(GROUP, "thing", VERSION))
    }

    @Test
    fun `a POM without a licence nor a parent names none`() {
        publish("thing", "")

        assertEquals(emptyList(), licenses.of(GROUP, "thing", VERSION))
    }

    @Test
    fun `a POM that cannot be read is said, not taken as one without a licence`() {
        val failure = assertFailsWith<GradleException> { licenses.of(GROUP, "thing", VERSION) }

        assertContains(failure.message.orEmpty(), "The POM of org.new:thing:1.0 could not be read")
    }

    @Test
    fun `a parent that cannot be read is said too, in what Gradle gives as the cause`() {
        publish("thing", parentNamed("parent"))

        val failure = assertFailsWith<GradleException> { licenses.of(GROUP, "thing", VERSION) }

        assertContains(failure.message.orEmpty(), "The POM of org.new:thing:1.0 could not be read")
        assertContains(
            generateSequence(failure.cause) { it.cause }.joinToString { it.message.orEmpty() },
            "org.new:parent"
        )
    }

    private fun publish(name: String, content: String) {
        val pom = File(folder, "$REPOSITORY/org/new/$name/$VERSION/$name-$VERSION.pom")
        pom.parentFile.mkdirs()

        pom.writeText(
            "<project><modelVersion>4.0.0</modelVersion>$content<groupId>$GROUP</groupId>" +
                "<artifactId>$name</artifactId><version>$VERSION</version><packaging>pom</packaging></project>"
        )
    }

    private fun parentNamed(name: String): String =
        "<parent><groupId>$GROUP</groupId><artifactId>$name</artifactId><version>$VERSION</version></parent>"

    private companion object {
        const val GROUP = "org.new"
        const val VERSION = "1.0"
        const val REPOSITORY = "repository"
        const val MIT = "<licenses><license><name>MIT</name><url>https://mit.example</url></license></licenses>"
    }
}
