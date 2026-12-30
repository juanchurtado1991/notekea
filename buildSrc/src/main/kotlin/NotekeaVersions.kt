import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

object NotekeaVersions {
    private const val RELEASE_TAG = "releaseTag"
    private const val LOCAL_BUILD = "m0-rc0"

    fun jdk(project: Project): Int = catalog(project, "jdk").toInt()

    fun ktlint(project: Project): String = catalog(project, "ktlint-cli")

    fun packageVersion(project: Project): String =
        (tagged(project) ?: ReleaseVersion.of(LOCAL_BUILD)).packageNumber(BuildHost.isMac)

    /** Null in a local build, which the app then shows as a development one. */
    fun displayVersion(project: Project): String? = tagged(project)?.shown

    private fun tagged(project: Project): ReleaseVersion? = project.providers
        .gradleProperty(RELEASE_TAG)
        .orNull
        ?.let(ReleaseVersion::of)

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
