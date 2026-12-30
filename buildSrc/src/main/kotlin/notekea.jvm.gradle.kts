import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.jetbrains.kotlin.compose.compiler.gradle.ComposeCompilerGradlePluginExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinTopLevelExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

plugins {
    id("org.jlleitschuh.gradle.ktlint")
}

private val ktlintRulesPath = ":ktlint-rules"

listOf("org.jetbrains.kotlin.jvm", "org.jetbrains.kotlin.multiplatform").forEach { kotlinPlugin ->
    pluginManager.withPlugin(kotlinPlugin) {
        extensions.getByType<KotlinTopLevelExtension>().jvmToolchain(
            NotekeaVersions.jdk(project)
        )
    }
}

pluginManager.withPlugin("org.jetbrains.kotlin.plugin.compose") {
    extensions.configure<ComposeCompilerGradlePluginExtension> {
        stabilityConfigurationFiles.add(
            rootProject.layout.projectDirectory.file("compose-stability.conf")
        )
    }
}

tasks.withType<KotlinCompilationTask<*>>().configureEach {
    compilerOptions.allWarningsAsErrors.set(true)
}

// A test that fails once in many runs, on a machine nobody has, leaves only its log.
tasks.withType<Test>().configureEach {
    testLogging.exceptionFormat = TestExceptionFormat.FULL
}

ktlint {
    version.set(NotekeaVersions.ktlint(project))
    android.set(true)
    verbose.set(true)
    ignoreFailures.set(false)
}

if (path != ktlintRulesPath) {
    dependencies {
        ktlintRuleset(project(ktlintRulesPath))
    }
}
