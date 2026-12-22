import org.gradle.api.Project
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register
import org.jetbrains.compose.desktop.application.dsl.JvmApplication
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.compose.desktop.application.tasks.AbstractSuggestModulesTask

private const val ICONS_FOLDER = "app/packaging"
private const val WINDOWS_ICON = "icon.ico"
private const val MAC_ICON = "icon.icns"
private const val LINUX_ICON = "icon.png"

/**
 * What Notekea and Notekea QA share as desktop apps: the toolchain's JDK in the installers, the same runtime, the same
 * versions, the embedding model and the video player's library bundled in, and the check of the runtime's modules.
 */
fun JvmApplication.notekeaDesktopApp(project: Project) {
    // Package the toolchain's JDK, not the one that runs Gradle, so the installers ship the JDK the app is built and
    // tested on.
    javaHome = project.extensions
        .getByType<JavaToolchainService>()
        .launcherFor {
            languageVersion.set(JavaLanguageVersion.of(NotekeaVersions.jdk(project)))
        }.get()
        .metadata.installationPath.asFile.absolutePath
    // Skiko and java-llama.cpp load native libraries; without this the JVM warns on every launch.
    jvmArgs += "--enable-native-access=ALL-UNNAMED"
    jvmArgs += memoryJvmArgs()
    jvmArgs += "-Dnotekea.version=${NotekeaVersions.displayVersion(project)}"
    jvmArgs += VideoPlayerNatives.LIBRARY_PATH
    nativeDistributions {
        // The embedding model goes with the app, read from compose.application.resources.dir.
        appResourcesRootDir.set(project.layout.buildDirectory.dir("app-resources"))
        targetFormats(TargetFormat.Deb, TargetFormat.Dmg, TargetFormat.Msi)
        packageVersion = NotekeaVersions.packageVersion(project)
        // Both apps show Notekea's logo.
        val icons = project.rootProject.layout.projectDirectory
            .dir(ICONS_FOLDER)
        windows { iconFile.set(icons.file(WINDOWS_ICON)) }
        macOS { iconFile.set(icons.file(MAC_ICON)) }
        linux { iconFile.set(icons.file(LINUX_ICON)) }
        // The JDK modules the installers keep (gradle.properties).
        modules(
            *project.providers
                .gradleProperty(
                    "notekea.runtimeModules"
                ).get()
                .split(",")
                .toTypedArray()
        )
    }
    val modelResources = EmbeddingModel.appResources(project)
    val videoNatives = VideoPlayerNatives.appResources(
        project,
        if (project.name == "app") "jvmRuntimeClasspath" else "runtimeClasspath"
    )
    project.tasks
        .matching {
            it.name == "prepareAppResources"
        }.configureEach { dependsOn(modelResources, videoNatives) }
    registerRuntimeCheck(project)
}

/**
 * JVM options that cost no speed: two compiler threads, a collection when idle, a heap that gives back what it does not
 * use, and on Linux a trim of the native heap. Built on each system.
 */
private fun memoryJvmArgs(): List<String> {
    val everywhere = listOf(
        "-XX:CICompilerCount=2",
        "-XX:G1PeriodicGCInterval=15000",
        "-XX:MaxHeapFreeRatio=20",
        "-XX:MinHeapFreeRatio=5"
    )
    val linux = listOf("-XX:+UnlockExperimentalVMOptions", "-XX:TrimNativeHeapInterval=10000")
    return if (BuildHost.isLinux) everywhere + linux else everywhere
}

/**
 * Registers `checkRuntimeModules` in `check`, reading what Compose's `suggestRuntimeModules` knows of the app, and for
 * Notekea `checkShippedLibraries`.
 */
private fun registerRuntimeCheck(project: Project) {
    val checkRuntimeModules = project.tasks.register<CheckRuntimeModulesTask>(
        "checkRuntimeModules"
    ) {
        description = "Fails when the packaged runtime lacks a JDK module the app needs"
        group = "verification"
        val suggest = project.tasks.named<AbstractSuggestModulesTask>("suggestRuntimeModules")
        classpath.from(suggest.map { it.files })
        mainJar.set(suggest.flatMap { it.launcherMainJar })
        javaHome.set(suggest.flatMap { it.javaHome })
        jvmTarget.set(suggest.flatMap { it.jvmTarget })
        // The packaged runtime's modules: notekea.runtimeModules plus the ones Compose always adds.
        packagedModules.set(suggest.flatMap { it.modules })
    }
    project.tasks.named("check") { dependsOn(checkRuntimeModules) }
    // Notekea QA runs its cases with Compose's test tools, so only Notekea itself must ship without them.
    if (project.name != "app") return
    val checkShippedLibraries = project.tasks.register<CheckShippedLibrariesTask>(
        "checkShippedLibraries"
    ) {
        description = "Fails when a test-only library would ship with the app"
        group = "verification"
        classpath.from(project.configurations.named("jvmRuntimeClasspath"))
    }
    project.tasks.named("check") { dependsOn(checkShippedLibraries) }
}
