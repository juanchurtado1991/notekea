import org.gradle.api.Project
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.jetbrains.compose.desktop.application.dsl.JvmApplication
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask
import org.jetbrains.compose.desktop.application.tasks.AbstractSuggestModulesTask

private const val DEB = "deb"
private const val ICONS_FOLDER = "app/packaging"
private const val WINDOWS_ICON = "icon.ico"
private const val MAC_ICON = "icon.icns"
private const val LINUX_ICON = "icon.png"

/** What macOS shows when Notekea first listens. Without them it gives silence, or ends the app. */
private val MAC_SOUND_REASONS =
    """
    <key>NSAudioCaptureUsageDescription</key>
    <string>Notekea records what the others say in a meeting to write it as a note. It stays on this Mac.</string>
    <key>NSMicrophoneUsageDescription</key>
    <string>Notekea records what you say in a meeting to write it as a note. It stays on this Mac.</string>
    """.trimIndent()

fun JvmApplication.notekeaDesktopApp(project: Project) {
    // Package the toolchain's JDK, not the one running Gradle, so installers ship the tested JDK.
    javaHome = project.extensions
        .getByType<JavaToolchainService>()
        .launcherFor {
            languageVersion.set(JavaLanguageVersion.of(NotekeaVersions.jdk(project)))
        }.get()
        .metadata.installationPath.asFile.absolutePath
    // Skiko and java-llama.cpp load native libraries; without this the JVM warns on every launch.
    jvmArgs += "--enable-native-access=ALL-UNNAMED"
    jvmArgs += memoryJvmArgs()
    NotekeaVersions.displayVersion(project)?.let { jvmArgs += "-Dnotekea.version=$it" }
    jvmArgs += VideoPlayerNatives.LIBRARY_PATH
    nativeDistributions {
        appResourcesRootDir.set(project.layout.buildDirectory.dir("app-resources"))
        targetFormats(TargetFormat.Deb, TargetFormat.Dmg, TargetFormat.Msi)
        packageVersion = NotekeaVersions.packageVersion(project)
        val icons = project.rootProject.layout.projectDirectory
            .dir(ICONS_FOLDER)
        windows { iconFile.set(icons.file(WINDOWS_ICON)) }
        macOS {
            iconFile.set(icons.file(MAC_ICON))
            infoPlist { extraKeysRawXml = MAC_SOUND_REASONS }
        }
        linux { iconFile.set(icons.file(LINUX_ICON)) }
        modules(
            *project.providers
                .gradleProperty(
                    "notekea.runtimeModules"
                ).get()
                .split(",")
                .toTypedArray()
        )
    }
    val classpath = if (project.name == "app") "jvmRuntimeClasspath" else "runtimeClasspath"
    val modelResources = EmbeddingModel.appResources(project)
    val videoNatives = VideoPlayerNatives.appResources(project, classpath)
    Licenses.inPackages(project, classpath)
    project.tasks
        .matching {
            it.name == "prepareAppResources"
        }.configureEach { dependsOn(modelResources, videoNatives) }
    registerRuntimeCheck(project)
    namePackagesOfEverySystem(project)
}

private fun namePackagesOfEverySystem(project: Project) {
    project.tasks.withType<AbstractJPackageTask>().matching { it.targetFormat == TargetFormat.Deb }.configureEach {
        doLast {
            destinationDir
                .get()
                .asFile
                .listFiles { file -> file.extension == DEB }
                .orEmpty()
                .forEach(DebDependencies::rewrite)
        }
    }
}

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
        packagedModules.set(suggest.flatMap { it.modules })
    }
    project.tasks.named("check") { dependsOn(checkRuntimeModules) }
    // Notekea QA runs cases with Compose's test tools, so only Notekea must ship without them.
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
