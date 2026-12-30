package app.notekea.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

abstract class ArchitectureTestBase {
    protected val allCodeScope = Konsist.scopeFromModule(moduleName = MODULE_NAME) +
        Konsist.scopeFromModule(KTLINT_RULES_MODULE_NAME) +
        Konsist.scopeFromModule(TEST_BUDDY_MODULE_NAME) +
        Konsist.scopeFromModule(TEST_BUDDY_CRASH_MODULE_NAME) +
        Konsist.scopeFromModule(AUTO_TEST_MODULE_NAME) +
        Konsist.scopeFromModule(BUILD_SRC_MODULE_NAME)
    protected val productionScope = Konsist.scopeFromProduction(MODULE_NAME)

    protected val shippedScope = productionScope + Konsist.scopeFromProduction(TEST_BUDDY_CRASH_MODULE_NAME)

    protected val runningCodeScope = shippedScope +
        Konsist.scopeFromProduction(TEST_BUDDY_MODULE_NAME) +
        Konsist.scopeFromProduction(AUTO_TEST_MODULE_NAME)

    protected val designSystemOnlyImports = listOf(
        "AlertDialog",
        "AssistChip",
        "Badge",
        "BadgedBox",
        "BasicAlertDialog",
        "Button",
        "Card",
        "Checkbox",
        "DropdownMenu",
        "DropdownMenuItem",
        "ElevatedButton",
        "ElevatedCard",
        "ExtendedFloatingActionButton",
        "FilledIconButton",
        "FilledTonalButton",
        "FilterChip",
        "FloatingActionButton",
        "IconButton",
        "InputChip",
        "LeadingIconTab",
        "ListItem",
        "ModalBottomSheet",
        "NavigationRail",
        "NavigationRailItem",
        "OutlinedButton",
        "OutlinedCard",
        "OutlinedTextField",
        "PrimaryTabRow",
        "RadioButton",
        "ScrollableTabRow",
        "SecondaryTabRow",
        "Slider",
        "Snackbar",
        "SuggestionChip",
        "Switch",
        "Tab",
        "TabRow",
        "TextButton",
        "TextField",
        "TooltipBox"
    ).map { "$MATERIAL3_PACKAGE.$it" }

    protected val forbiddenDomainImportPrefixes = listOf(
        "androidx.",
        "app.cash.sqldelight.",
        "co.touchlab.kermit.",
        "com.ghost.",
        "com.russhwolf.",
        "net.ladenthin.",
        "io.ktor.",
        "java.",
        "javax.",
        "okio.",
        "org.apache.lucene.",
        "org.eclipse.jgit.",
        "org.jetbrains.compose.",
        "org.koin."
    )

    protected fun topLevelTypeCount(file: KoFileDeclaration): Int = file.classes(includeNested = false).size +
        file.interfaces(false).size +
        file.objects(false).size

    protected fun featureOf(packageName: String?): String? = partOf(FEATURE_PACKAGE_PREFIX, packageName)

    protected fun corePartOf(packageName: String?): String? = partOf(CORE_PACKAGE_PREFIX, packageName)

    private fun partOf(prefix: String, packageName: String?): String? = packageName
        ?.takeIf { it.startsWith(prefix) }
        ?.removePrefix(prefix)
        ?.substringBefore('.')

    protected fun filesInLayer(layer: String): List<KoFileDeclaration> =
        productionScope.files.filter { isInLayer(it, layer) }

    protected fun importsLayer(
        importName: String,
        layers: List<String>
    ): Boolean = layers.any { isInLayer(importName, it) }

    protected fun isInLayer(file: KoFileDeclaration, layer: String): Boolean =
        file.packagee?.name?.let { isInLayer(it, layer) } == true

    private fun isInLayer(name: String, layer: String): Boolean =
        name.split(".").contains(layer) || corePartOf(name) in CORE_PARTS_OF_LAYER[layer].orEmpty()

    companion object {
        const val APP_PACKAGE_PREFIX = "app.notekea."
        const val BASE_VIEW_MODEL = "BaseViewModel"
        const val BUILD_SRC_MODULE_NAME = "buildSrc"
        const val COLOR_LITERAL = "Color(0x"
        const val COMMON_MAIN = "commonMain"
        const val COMMON_PART = "common"
        const val CORE_PACKAGE_PREFIX = "app.notekea.core."
        const val FEATURE_PACKAGE_PREFIX = "app.notekea.feature."
        const val SHELL_PACKAGE_PREFIX = "app.notekea.shell"
        const val DATA_LAYER = "data"
        const val DI_LAYER = "di"
        const val DIRECT_DISPATCHER_PATTERN = "Dispatchers\\.(IO|Default|Main|Unconfined)"
        const val DISPATCHERS_IMPLEMENTATION = "JvmAppDispatchers"
        const val DOMAIN_LAYER = "domain"
        const val DIRECT_TIME_PATTERN =
            "\\b(Instant|Local(Date|DateTime|Time)|(Offset|Zoned)DateTime)\\.now\\(\\)|currentTimeMillis\\(\\)"
        const val ICON_LIBRARY_PACKAGE = "com.composables.icons"
        const val ICONS_FILE = "NotekeaIcons"
        const val KTLINT_RULES_MODULE_NAME = "ktlint-rules"
        const val KOIN_COMPONENT_IMPORT = "org.koin.core.component.KoinComponent"
        const val MODULE_NAME = "app"
        const val JAVA_REFERENCE_PATTERN = "\\bjavax?\\.[a-z]+\\."
        const val OS_NAME_PROPERTY = "\"os.name\""
        const val PRESENTATION_LAYER = "presentation"
        const val AUTO_TEST_MODULE_NAME = "auto-test"
        const val SYSTEM_CLOCK = "Clock.System"
        const val SYSTEM_ENVIRONMENT_IMPLEMENTATION = "JvmSystemEnvironment"
        const val TEST_BUDDY_CRASH_MODULE_NAME = "test-buddy-crash"
        const val TEST_BUDDY_MODULE_NAME = "test-buddy"
        const val MATERIAL3_PACKAGE = "androidx.compose.material3"
        const val PREVIEW_ANNOTATION = "Preview"
        const val JSON_ANNOTATION = "GhostSerialization"
        const val ROOT_FILE = "NotekeaRoot"
        const val CONTENT_SUFFIX = "Content"
        const val STATE_SUFFIX = "State"
        const val THEME_PACKAGE = "app.notekea.core.designsystem.theme"
        val APP_PARTS = setOf("core", "di", "feature", "shell")
        val CORE_PARTS_OF_LAYER = mapOf(
            DOMAIN_LAYER to setOf(COMMON_PART),
            PRESENTATION_LAYER to setOf("designsystem", "ui")
        )
        val DESIGN_SYSTEM_PACKAGES = listOf("app.notekea.core.designsystem.components", THEME_PACKAGE)
    }
}
