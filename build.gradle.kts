import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension

plugins {
    alias(libs.plugins.ghost) apply false
    alias(libs.plugins.kover)
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.sqldelight) apply false
}

private val gitHooksDirectory = ".githooks"
private val koverPluginId = "org.jetbrains.kotlinx.kover"
private val minimumLineCoveragePercent = 80

fun KoverProjectExtension.applyNotekeaCoverageRules() {
    reports {
        filters {
            excludes {
                annotatedBy("androidx.compose.runtime.Composable")
                classes(
                    "*ComposableSingletons*",
                    "app.notekea.MainKt",
                    "app.notekea.CrashReportsKt",
                    "app.notekea.autotest.QaMainKt",
                    // Talks to the desktop or starts processes, so it is checked in the QA run, not by unit tests.
                    "com.testbuddy.crash.CrashActions",
                    "com.testbuddy.crash.ClipboardKt",
                    "com.testbuddy.crash.SwingCrashNotice",
                    "com.testbuddy.app.DesktopActions",
                    "com.testbuddy.app.AppProcess",
                    "com.testbuddy.app.OutputCapture",
                    "com.testbuddy.TestBuddyMainKt",
                    // Its tests load the real embedding model, so they run nightly (modelTest), not in `check`.
                    "app.notekea.core.embedding.data.LlamaTextEmbedder*",
                    "app.notekea.core.embedding.di.EmbeddingModuleKt",
                    "app.notekea.resources.*",
                    "app.notekea.*.data.*Serializer*",
                    "com.ghost.serialization.generated.*",
                    "app.notekea.db.*"
                )
            }
        }
        verify {
            rule {
                minBound(minimumLineCoveragePercent)
            }
        }
    }
}

dependencies {
    kover(projects.app)
    kover(projects.ktlintRules)
    kover(projects.testBuddy)
    kover(projects.testBuddyCrash)
    kover(projects.autoTest)
}

kover {
    applyNotekeaCoverageRules()
}

subprojects {
    pluginManager.withPlugin(koverPluginId) {
        extensions.configure<KoverProjectExtension> {
            applyNotekeaCoverageRules()
        }
    }
}

// buildSrc is a build of its own, so `check` has to ask for its tests.
tasks.register<GradleBuild>("check") {
    description = "Checks the build's own code; every module adds its own check to the same command"
    group = "verification"
    dir = file("buildSrc")
    buildName = "buildSrcCheck"
    tasks = listOf("check")
}

tasks.register<GradleBuild>("ktlintFormat") {
    description = "Formats the build's own code; every module adds its own format to the same command"
    group = "formatting"
    dir = file("buildSrc")
    buildName = "buildSrcFormat"
    tasks = listOf("ktlintFormat")
}

tasks.register<Exec>("installGitHooks") {
    description = "Points git at the versioned hooks in $gitHooksDirectory (pre-commit: lint and the unit tests)."
    group = "git hooks"
    val isGitRepository = rootDir.resolve(".git").exists()
    onlyIf { isGitRepository }
    commandLine("git", "config", "core.hooksPath", gitHooksDirectory)
}
