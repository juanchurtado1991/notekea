import org.gradle.api.Project
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.register

/** The file with the licences of all an installer carries, which Settings → About opens. */
object Licenses {
    private const val FOLDER = "licenses"
    private const val FILE_NAME = "LICENSES.txt"
    private const val TASK = "writeLicenses"
    private const val WRITTEN_TEXTS = "app/packaging/licenses"
    private const val LICENSE = "LICENSE"
    private const val NOTICE = "NOTICE"

    fun appResources(project: Project, classpath: String): TaskProvider<LicensesTask> {
        val root = project.rootProject.layout.projectDirectory

        val licenses = project.tasks.register<LicensesTask>(TASK) {
            description = "Writes the licences of all the installer carries; fails when one is not known"
            group = "verification"
            libraries.set(shippedLibraries(project, classpath))
            license.set(root.file(LICENSE))
            notice.set(root.file(NOTICE))
            writtenTexts.set(root.dir(WRITTEN_TEXTS))
            file.set(
                project.layout.buildDirectory.file(
                    "app-resources/${EmbeddingModel.COMMON_RESOURCES}/$FOLDER/$FILE_NAME"
                )
            )
        }

        project.tasks.named("check") { dependsOn(licenses) }
        return licenses
    }

    private fun shippedLibraries(project: Project, classpath: String): Provider<List<ShippedLibrary>> {
        val poms = PomLicenses(project)

        return project.configurations
            .getByName(classpath)
            .incoming
            .artifactView { componentFilter { it is ModuleComponentIdentifier } }
            .artifacts
            .resolvedArtifacts
            .map { artifacts ->
                artifacts
                    .groupBy({ it.id.componentIdentifier as ModuleComponentIdentifier }, { it.file })
                    .map { (id, jars) ->
                        ShippedLibrary(
                            id.group,
                            id.module,
                            id.version,
                            poms.of(id.group, id.module, id.version),
                            jars.sorted()
                        )
                    }
            }
    }
}
