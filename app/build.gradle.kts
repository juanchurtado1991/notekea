plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
    alias(libs.plugins.ksp)
    alias(libs.plugins.ghost)
    alias(libs.plugins.sqldelight)
    id("notekea.jvm")
    alias(libs.plugins.kover)
}

private val modelTestPattern = "*RealModelTest"
private val chatModelTestPattern = "*ChatModelTest"
private val architectureTestPattern = "app.notekea.architecture.*"
private val chatModelsGradleProperty = "chatModels"
private val chatModelsSystemProperty = "notekea.chat.models"
private val appPackageName = "Notekea"
private val androidCompileSdk = 36
private val androidMinSdk = 26
private val androidNamespace = "app.notekea"
private val galleryGradleProperty = "gallery"
private val gallerySystemProperty = "notekea.gallery"
private val mainClassName = "app.notekea.MainKt"
private val appBundleId = "app.notekea"

private val bundledSampleVault = layout.buildDirectory.dir("generated/sample-vault")

val bundleSampleVault = tasks
    .register<Sync>("bundleSampleVault") {
        fromTracked(rootProject.file("smoke-data/vaults/Sample Vault"))
        into(bundledSampleVault.map { it.dir("sample-vault") })
        writeIndex()
    }
private val appDescription = "Local-first notes, compatible with Obsidian vaults"
private val appVendor = "Notekea"
private val linuxAppCategory = "Office"
// Never change it: Windows uses this ID to recognize a newer installer as an update.
private val windowsUpgradeUuid = "8a661b42-78a2-4f14-83a6-1249b614b495"

kotlin {
    jvm()

    android {
        namespace = androidNamespace
        compileSdk = androidCompileSdk
        minSdk = androidMinSdk
        androidResources {
            enable = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.components.resources)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
            implementation(libs.compose.ui.tooling.preview)
            implementation(libs.filekit.dialogs.compose)
            implementation(libs.ghost.ktor)
            implementation(libs.icons.lucide.cmp)
            implementation(libs.jetbrains.markdown)
            implementation(libs.kermit)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.koin.core)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.markdown.renderer.code)
            implementation(libs.markdown.renderer.m3)
            implementation(libs.multiplatform.settings)
            implementation(libs.okio)
            implementation(libs.sqldelight.runtime)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.multiplatform.settings.test)
            implementation(libs.okio.fakefilesystem)
            implementation(libs.turbine)
        }

        jvmMain {
            resources.srcDir(files(bundledSampleVault).builtBy(bundleSampleVault))
        }

        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(projects.testBuddyCrash)

            implementation(libs.directory.watcher)
            implementation(libs.java.keyring)
            implementation(libs.composemediaplayer)
            implementation(libs.jna)
            implementation(libs.jgit)
            implementation(libs.pdfbox)
            implementation(libs.tika.core)
            implementation(libs.tika.parser.html)
            implementation(libs.tika.parser.microsoft)
            implementation(libs.tika.parser.miscoffice)
            implementation(libs.tika.parser.pdf)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.llama)
            LlamaNatives.dependencies(library = libs.llama.get()).forEach { implementation(it) }
            implementation(libs.lucene.core)
            implementation(libs.lucene.analysis.common)
            implementation(libs.sqldelight.sqlite.driver)
        }

        jvmTest.dependencies {
            implementation(libs.konsist)
            implementation(libs.poi.ooxml.full)
            implementation(libs.compose.ui.test)
        }
    }
}

dependencies {
    "androidRuntimeClasspath"(libs.compose.ui.tooling)
}

sqldelight {
    databases {
        create("NotekeaDatabase") {
            packageName.set("app.notekea.db")
        }
    }
}

ktlint {
    filter {
        exclude("**/build/**")
        exclude("**/generated/**")
        // Compare files, not path strings, so excluding build/ also works with Windows backslashes.
        val buildDirectory = layout.buildDirectory.get().asFile
        exclude { element -> element.file.startsWith(buildDirectory) }
    }
}

tasks.withType<org.jlleitschuh.gradle.ktlint.tasks.BaseKtLintCheckTask>().configureEach {
    workerMaxHeapSize.set("1024m")
}

listOf(
    org.jlleitschuh.gradle.ktlint.tasks.KtLintCheckTask::class,
    org.jlleitschuh.gradle.ktlint.tasks.KtLintFormatTask::class
).forEach { type ->
    tasks.withType(type).configureEach {
        dependsOn(tasks.matching { it.name.startsWith("ksp") })
        if (name.contains("KotlinScripts")) {
            enabled = false
        }
    }
}

tasks.matching { it.name.startsWith("compileKotlin") }.configureEach {
    dependsOn(":installGitHooks")
}

tasks.withType<JavaExec>().matching { it.name == "run" }.configureEach {
    if (project.hasProperty(galleryGradleProperty)) {
        systemProperty(gallerySystemProperty, true)
    }
}

compose.resources {
    packageOfResClass = "app.notekea.resources"
    publicResClass = false
}

compose.desktop {
    application {
        mainClass = mainClassName
        notekeaDesktopApp(project = project)

        nativeDistributions {
            packageName = appPackageName
            description = appDescription
            vendor = appVendor

            windows {
                menu = true
                menuGroup = appPackageName
                shortcut = true
                upgradeUuid = windowsUpgradeUuid
            }
            macOS {
                bundleID = appBundleId
                dockName = appPackageName
            }
            linux {
                shortcut = true
                menuGroup = linuxAppCategory
                appCategory = linuxAppCategory
            }
        }
    }
}

val downloadEmbeddingModel = EmbeddingModel.registerDownload(project)

private val testedSmokeData = fileTree(rootProject.file("smoke-data")) { exclude("scratch*/**") }

val jvmTest = tasks.named<Test>("jvmTest") {
    inputs.files(testedSmokeData).withPropertyName("testedSmokeData").withPathSensitivity(PathSensitivity.RELATIVE)

    filter {
        excludeTestsMatching(modelTestPattern)
        excludeTestsMatching(chatModelTestPattern)
        excludeTestsMatching(architectureTestPattern)
    }
}
tasks.withType<Test>().configureEach {
    systemProperty("user.language", "en")
    systemProperty("user.country", "US")
}

fun registerTestsOf(name: String, pattern: String, configure: Test.() -> Unit) = tasks.register<Test>(name) {
    group = "verification"
    testClassesDirs = jvmTest.get().testClassesDirs
    classpath = jvmTest.get().classpath
    useJUnit()
    filter { includeTestsMatching(pattern) }
    configure()
}

fun registerModelTest(name: String, pattern: String, configure: Test.() -> Unit) = registerTestsOf(name, pattern) {
    dependsOn(downloadEmbeddingModel)
    systemProperty(EmbeddingModel.TEST_PROPERTY, EmbeddingModel.file(project).asFile.absolutePath)
    configure()
}

// Konsist keeps every parsed file until its process ends (about 191 MB), so it runs in its own.
val architectureTest = registerTestsOf("architectureTest", architectureTestPattern) {
    description = "Runs the architecture tests"
    // These tests read the whole repository, more than the task's inputs say.
    outputs.upToDateWhen { false }
    outputs.doNotCacheIf("they read the whole repository") { true }
}

tasks.named("check") { dependsOn(architectureTest) }

registerModelTest("modelTest", modelTestPattern) {
    description = "Runs the tests that load the bundled embedding model"
}

registerModelTest("chatModelTest", chatModelTestPattern) {
    description = "Runs the tests that load a chat model, from the folder given as -PchatModels"
    systemProperty(chatModelsSystemProperty, providers.gradleProperty(chatModelsGradleProperty).getOrElse(""))
    systemProperty("notekea.chat.size", providers.gradleProperty("chatSize").getOrElse("compact"))
    systemProperty("notekea.chat.gpu", providers.gradleProperty("chatGpu").getOrElse("true"))
    systemProperty("notekea.chat.agent", providers.gradleProperty("chatAgent").getOrElse("false"))
    systemProperty("notekea.chat.probes", providers.gradleProperty("chatProbes").getOrElse(""))
    systemProperty("notekea.chat.vault", providers.gradleProperty("chatVault").getOrElse(""))
    systemProperty("notekea.chat.web", providers.gradleProperty("chatWeb").getOrElse(""))
    // Only the tasks that hold one of these words, comma separated; or those a file lists, one a line.
    systemProperty("notekea.chat.tasks", providers.gradleProperty("chatTasks").getOrElse(""))
    systemProperty("notekea.chat.taskFile", providers.gradleProperty("chatTaskFile").getOrElse(""))
    // sample, all or sealed: sealed only for the final number (docs/eval.md).
    systemProperty("notekea.chat.pool", providers.gradleProperty("chatPool").getOrElse("sample"))
    systemProperty("notekea.cards.judged", providers.gradleProperty("cardsJudged").getOrElse(""))
    systemProperty("notekea.chat.poolSeed", providers.gradleProperty("chatPoolSeed").getOrElse("1"))
    systemProperty("notekea.chat.poolExams", providers.gradleProperty("chatPoolExams").getOrElse("10"))
    // sample, all or sealed, as the pool.
    systemProperty("notekea.web.exams", providers.gradleProperty("webExams").getOrElse("sample"))
    systemProperty("notekea.web.examsSeed", providers.gradleProperty("webExamsSeed").getOrElse("1"))
    // The folder of a web run whose where-to-buy answers are judged, and the one that keeps the pages downloaded.
    systemProperty("notekea.web.shops", providers.gradleProperty("webShops").getOrElse(""))
    systemProperty("notekea.web.pages", providers.gradleProperty("webPages").getOrElse(""))
    // No call reaches the model or the web, and one with no kept reply fails: it proves the prompts are as they were.
    val isReplayOnly = providers
        .gradleProperty("chatReplayOnly")
        .orElse(providers.environmentVariable("NOTEKEA_REPLAY_ONLY"))
        .map { it == "true" || it == "1" }
        .getOrElse(false)
    systemProperty("notekea.web.replay", providers.gradleProperty("webReplay").getOrElse(isReplayOnly.toString()))
    // The folder the model's replies are kept in and read from.
    systemProperty("notekea.chat.replies", providers.gradleProperty("chatReplies").getOrElse(""))
    systemProperty("notekea.chat.replayOnly", isReplayOnly.toString())
    systemProperty("notekea.roleplay", providers.gradleProperty("rolePlay").getOrElse(""))
    systemProperty("notekea.stepmemory", providers.gradleProperty("stepMemory").getOrElse(""))
    maxHeapSize = "2g"
    outputs.upToDateWhen { false }
}

// kotlinx-coroutines-test, from the video library, replaces Swing's main dispatcher in the uber jar and breaks video.
configurations.named("jvmRuntimeClasspath") {
    exclude(group = "org.jetbrains.kotlinx", module = "kotlinx-coroutines-test")
    exclude(group = "org.jetbrains.kotlinx", module = "kotlinx-coroutines-test-jvm")
}
