import org.gradle.api.Project
import org.gradle.testfixtures.ProjectBuilder
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LicensesTest {
    private val folder = Files.createTempDirectory("packages").toFile()

    private val project: Project = ProjectBuilder.builder().withProjectDir(folder).build().also { project ->
        project.configurations.create(CLASSPATH)
        project.tasks.register("check")
        project.tasks.register("prepareAppResources")
        project.tasks.register("createDistributable", AbstractJPackageTask::class.java, TargetFormat.AppImage)
        project.tasks.register("packageDeb", AbstractJPackageTask::class.java, TargetFormat.Deb)
        Licenses.inPackages(project, CLASSPATH)
    }

    @AfterTest
    fun tearDown() {
        folder.deleteRecursively()
    }

    @Test
    fun `the licences are written for every package and for check`() {
        listOf("createDistributable", "packageDeb", "check").forEach {
            assertEquals(true, WRITE_LICENSES in neededBy(it), it)
        }
    }

    @Test
    fun `what a development run prepares does not need the licences`() {
        assertEquals(false, WRITE_LICENSES in neededBy("prepareAppResources"))
    }

    private fun neededBy(task: String): List<String> =
        project.tasks
            .getByName(task)
            .let { it.taskDependencies.getDependencies(it) }
            .map { it.name }

    private companion object {
        const val CLASSPATH = "runtimeClasspath"
        const val WRITE_LICENSES = "writeLicenses"
    }
}
