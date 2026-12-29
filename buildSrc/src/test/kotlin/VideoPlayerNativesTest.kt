import org.gradle.testfixtures.ProjectBuilder
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertTrue

class VideoPlayerNativesTest {
    private val folder = Files.createTempDirectory("video-natives").toFile()

    @AfterTest
    fun tearDown() {
        folder.deleteRecursively()
    }

    @Test
    fun `this system's library is taken out of the player's jar`() {
        val copied = nativesOf(jar("mediaplayer-jvm-1.0.jar", PLATFORMS))
        assertEquals(1, copied.size)
    }

    @Test
    fun `a player's jar without the library fails the build`() {
        assertNoLibrary(jar("mediaplayer-jvm-2.0.jar", listOf("moved-elsewhere")))
    }

    @Test
    fun `a classpath without the player's jar fails the build`() {
        assertNoLibrary(jar("renamed-player-1.0.jar", PLATFORMS))
    }

    private fun assertNoLibrary(jar: File) {
        val failure = assertFails { nativesOf(jar) }
        val messages = generateSequence(failure) { it.cause }.map { it.message.orEmpty() }
        assertTrue(messages.any { it.startsWith("No composemediaplayer/native/") }, failure.stackTraceToString())
    }

    private fun nativesOf(jar: File): Set<File> {
        val project = ProjectBuilder.builder().withProjectDir(folder).build()
        project.configurations.create(CLASSPATH)
        project.dependencies.add(CLASSPATH, project.files(jar))

        return VideoPlayerNatives
            .appResources(project, CLASSPATH)
            .get()
            .source
            .files
    }

    private fun jar(name: String, platforms: List<String>): File = File(folder, name).also { file ->
        ZipOutputStream(file.outputStream()).use { zip ->
            platforms.forEach {
                zip.putNextEntry(ZipEntry("composemediaplayer/native/$it/library"))
                zip.closeEntry()
            }
        }
    }

    private companion object {
        const val CLASSPATH = "player"
        val PLATFORMS = listOf(
            "darwin-aarch64",
            "darwin-x86-64",
            "linux-aarch64",
            "linux-x86-64",
            "win32-arm64",
            "win32-x86-64"
        )
    }
}
