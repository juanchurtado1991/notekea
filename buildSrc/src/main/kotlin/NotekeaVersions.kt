import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

object NotekeaVersions {
    fun jdk(project: Project): Int = catalog(project, "jdk").toInt()

    fun ktlint(project: Project): String = catalog(project, "ktlint-cli")

    fun packageVersion(
        project: Project
    ): String = project.providers
        .gradleProperty("packageVersion")
        .getOrElse(catalog(project, "notekea-package"))

    fun displayVersion(project: Project): String = catalog(project = project, name = "notekea") +
        project.providers
            .gradleProperty("releaseName")
            .map { " ($it)" }
            .getOrElse("")

    private fun catalog(
        project: Project,
        name: String
    ): String = project.extensions
        .getByType<VersionCatalogsExtension>()
        .named("libs")
        .findVersion(name)
        .get()
        .requiredVersion
}
