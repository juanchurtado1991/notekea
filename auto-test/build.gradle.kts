import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
    id("notekea.jvm")
    alias(libs.plugins.kover)
}

private val appName = "Notekea QA"
private val mainClassName = "app.notekea.autotest.QaMainKt"

private val smokeDataFolders = listOf("vaults", "notes", "daily", "templates", "attachments", "outside")

private val bundledSmokeData = layout.buildDirectory.dir("generated/smoke-data")
private val maxForks = 4

kotlin {
    compilerOptions { optIn.add("androidx.compose.ui.test.ExperimentalTestApi") }
}

dependencies {
    implementation(projects.app)
    implementation(projects.testBuddy)
    implementation(compose.desktop.currentOs)
    implementation(libs.koin.core)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.okio)
    implementation(libs.multiplatform.settings)
    implementation(libs.jgit)

    testImplementation(libs.pdfbox)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlin.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// The smoke data carries an index of its files: a jar cannot list a folder.
val bundleSmokeData = tasks.register<Sync>("bundleSmokeData") {
    from(rootProject.file("smoke-data")) {
        smokeDataFolders.forEach { include("$it/**") }
    }

    into(
        bundledSmokeData.map { it.dir("smoke-data") }
    )

    writeIndex()
}

sourceSets.main { resources.srcDir(files(bundledSmokeData).builtBy(bundleSmokeData)) }

private val chatModels = providers.gradleProperty("chatModels").orNull

private val caseProperties = mapOf(
    "notekea.autotest.cases" to providers.gradleProperty("cases").orNull,
    "notekea.autotest.chatModels" to chatModels
).filterValues { it != null }

private val testedFiles = files(
    rootProject.file("docs/MVP_SMOKE_TEST.md"),
    rootProject.file("smoke-data/smoke.sh"),
    "pending-cases.txt"
)

tasks.test {
    useJUnitPlatform()
    systemProperties(caseProperties)
    inputs.files(testedFiles).withPropertyName("testedFiles").withPathSensitivity(PathSensitivity.RELATIVE)

    // The first runTest in a JVM fixes every case's outer bound, so it is raised here; case timeouts still apply.
    systemProperty("kotlinx.coroutines.test.default_timeout", "20m")

    // Each case starts the whole app with a global Koin, hence separate forks; 512 MB runs out on macOS.
    maxHeapSize = "2g"

    maxParallelForks =
        (Runtime.getRuntime().availableProcessors() / 2).coerceIn(
            minimumValue = 1,
            maximumValue = maxForks
        )

    testLogging {
        events(TestLogEvent.FAILED)
        exceptionFormat = TestExceptionFormat.FULL
    }

    systemProperty(
        "testbuddy.workFolder",
        layout.buildDirectory
            .dir("reports/tests/test-buddy")
            .get()
            .asFile.path
    )
}

tasks.register<Test>("smokeRun") {
    description = "Runs the automated smoke runs and records the memory of each"
    group = "verification"
    val test = tasks.test.get()
    testClassesDirs = test.testClassesDirs
    classpath = test.classpath
    useJUnitPlatform()

    filter { includeTestsMatching("app.notekea.smokerun.*") }

    systemProperty(
        "notekea.smokeRun.reportDir",
        layout.buildDirectory
            .dir("reports/smoke-runs")
            .get()
            .asFile.path
    )

    systemProperty(
        "notekea.smokeRun.idleSeconds",
        providers.gradleProperty("idleSeconds").getOrElse("0")
    )

    providers
        .gradleProperty("smokeJvmArgs")
        .orNull
        ?.let { jvmArgs(it.split(" ").filter(String::isNotBlank)) }

    providers
        .gradleProperty("mallocArenaMax")
        .orNull
        ?.let { environment("MALLOC_ARENA_MAX", it) }

    providers
        .gradleProperty("realModel")
        .orNull
        ?.let {
            val resources = rootProject.file("app/build/app-resources/common")
            systemProperty("compose.application.resources.dir", resources.path)
        }

    // A fresh JVM per test class, so a run is measured without what earlier runs left behind.
    forkEvery = 1
    outputs.upToDateWhen { false }

    // Only when asked for: `check` already runs the same smoke runs in `test`.
    onlyIf {
        gradle.startParameter.taskNames.any { it.endsWith("smokeRun") }
    }
}

compose.desktop {
    application {
        mainClass = mainClassName
        notekeaDesktopApp(project = project)

        nativeDistributions {
            packageName = appName
            description = "Notekea with its tests, for testers before a release"
            vendor = "Notekea"

            windows {
                menu = true
                menuGroup = "Notekea"
                // Never change it: a newer Notekea QA installer updates the installed one by this ID.
                upgradeUuid = "3c2f0b7e-5a41-4d0e-9a8e-6f1d2b7c4e19"
            }

            macOS {
                bundleID = "app.notekea.autotest"
            }

            linux {
                shortcut = true
                menuGroup = "Development"
            }
        }
    }
}

tasks
    .withType<JavaExec>()
    .matching { it.name == "run" }
    .configureEach { systemProperties(caseProperties) }

tasks.register("packageQa") {
    description = "Builds the Notekea QA installer of this system"
    group = "distribution"
    dependsOn("packageDistributionForCurrentOS")
}
