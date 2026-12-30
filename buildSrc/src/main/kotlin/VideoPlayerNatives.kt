import org.gradle.api.Project
import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType

/** Else the library is copied to `~/.cache/composemediaplayer`, and videos fail where that is not writable. */
object VideoPlayerNatives {
    private const val FOLDER = "natives"
    private const val JAR = "mediaplayer-jvm"
    private const val RESOURCE_ROOT = "composemediaplayer/native"
    private const val APP_RESOURCES = "\$APPDIR/resources"

    const val LIBRARY_PATH = "-Djava.library.path=$APP_RESOURCES/$FOLDER"

    fun appResources(
        project: Project,
        classpath: String
    ): TaskProvider<Sync> {
        val natives = project.tasks.register<Sync>("videoPlayerNatives") {
            description = "Puts ComposeMediaPlayer's native library in the app's resources"
            val jars = project.configurations.getByName(classpath)
            from(
                project.provider {
                    val library = "$RESOURCE_ROOT/${platform()}/*"

                    val found = jars
                        .filter { it.name.startsWith(JAR) }
                        .map { jar -> project.zipTree(jar).matching { include(library) } }

                    // An app without the library starts, and plays no video.
                    check(found.any { !it.isEmpty }) { "No $library in a $JAR jar of $classpath" }

                    found
                }
            ) {
                eachFile { path = name }
                includeEmptyDirs = false
            }
            into(project.layout.buildDirectory.dir("app-resources/${EmbeddingModel.COMMON_RESOURCES}/$FOLDER"))
        }

        project.tasks.withType<JavaExec>().matching { it.name == "run" }.configureEach {
            doFirst {
                val resources = jvmArgs
                    .orEmpty()
                    .firstOrNull { it.startsWith("-Dcompose.application.resources.dir=") }
                    ?.substringAfter("=")
                    ?: return@doFirst

                jvmArgs = jvmArgs.orEmpty().map { it.replace(APP_RESOURCES, resources) }
            }
        }

        return natives
    }

    private fun platform(): String = when {
        BuildHost.isWindows -> if (BuildHost.isArm) "win32-arm64" else "win32-x86-64"
        BuildHost.isMac -> if (BuildHost.isArm) "darwin-aarch64" else "darwin-x86-64"
        else -> if (BuildHost.isArm) "linux-aarch64" else "linux-x86-64"
    }
}
