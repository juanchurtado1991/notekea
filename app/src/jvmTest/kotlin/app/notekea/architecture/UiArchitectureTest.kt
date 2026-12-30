package app.notekea.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import kotlin.test.Test

class UiArchitectureTest : ArchitectureTestBase() {

    @Test
    fun `icons come from NotekeaIcons, never from the icon library`() {
        productionScope
            .files
            .filterNot { it.name == ICONS_FILE }
            .assertFalse(
                additionalMessage = "LIBRARIES.md §2: add the icon to NotekeaIcons and use it from there"
            ) { file ->
                file.imports.any { it.name.startsWith(ICON_LIBRARY_PACKAGE) }
            }
    }

    @Test
    fun `the content of every screen has a preview in its file`() {
        val states = productionScope.classes().map { it.name }.toSet()

        productionScope
            .files
            .filter { file ->
                file.name.endsWith(CONTENT_SUFFIX) && file.name.removeSuffix(CONTENT_SUFFIX) + STATE_SUFFIX in states
            }.assertTrue(additionalMessage = "GUIDELINES.md §6: add a @Preview named <Screen>Content…Preview") { file ->
                file.functions(false, false).any {
                    it.hasAnnotationWithName(PREVIEW_ANNOTATION) && it.name.startsWith(file.name)
                }
            }
    }

    @Test
    fun `a test draws with headlessScene, or gives its scene a clock of its own`() {
        val rawScenes = Regex("""\bImageComposeScene\((?![^{]*coroutineContext)""")

        Konsist
            .scopeFromTest()
            .files
            .filterNot { it.name == "UiArchitectureTest" }
            .assertFalse(additionalMessage = "HeadlessScene.kt says why") { rawScenes.containsMatchIn(it.text) }
    }

    @Test
    fun `the Auto-Test's gestures are sent from the UI thread`() {
        val rawGestures = Regex("""\bperform(Click|(Key|Mouse|MultiModal|Touch|Trackpad)Input)\b""")

        (Konsist.scopeFromModule(TEST_BUDDY_MODULE_NAME) + Konsist.scopeFromModule(AUTO_TEST_MODULE_NAME))
            .files
            .filterNot { it.name == "Gestures" }
            .assertFalse(additionalMessage = "Gestures.kt says why") { rawGestures.containsMatchIn(it.text) }
    }

    @Test
    fun `hard-coded colors only live in the theme`() {
        productionScope
            .files
            .filterNot {
                it.packagee?.name?.startsWith(prefix = THEME_PACKAGE) == true
            }.assertFalse(additionalMessage = "ARCHITECTURE.md §1: use theme tokens") {
                it.text.contains(COLOR_LITERAL)
            }
    }

    @Test
    fun `the window's locals are provided in one root, shared with the Auto-Test's cases`() {
        val rootLocals = listOf(
            "LocalShortcutDispatcher",
            "LocalFileDrop",
            "LocalAppVersion",
            "LocalResizePointerIcon"
        )

        (productionScope + Konsist.scopeFromProduction(AUTO_TEST_MODULE_NAME))
            .files
            .filterNot { it.name == ROOT_FILE }
            .assertFalse(additionalMessage = "audit 64: provide them in NotekeaRoot") { file ->
                rootLocals.any { local -> file.text.contains("$local provides") }
            }
    }

    @Test
    fun `an address is opened with the app's opener, never with Compose's, which fails the window on a bad one`() {
        productionScope
            .files
            .assertFalse(additionalMessage = "Use LocalLinkOpening") { it.text.contains("LocalUriHandler.current") }
    }

    @Test
    fun `reusable material components are only used inside the design system`() {
        productionScope
            .files
            .filterNot { file ->
                DESIGN_SYSTEM_PACKAGES.any {
                    file.packagee?.name?.startsWith(prefix = it) == true
                }
            }.assertFalse(
                additionalMessage = "ARCHITECTURE.md §11: use or add a component in the design system's components"
            ) { file ->
                file.imports.any {
                    val isMaterialWildcard = it
                        .text
                        .trim()
                        .endsWith("$MATERIAL3_PACKAGE.*")

                    isMaterialWildcard || it.name in designSystemOnlyImports
                }
            }
    }

    @Test
    fun `what a click acts on shows the hand under the pointer`() {
        productionScope
            .files
            .filterNot {
                it.name in ARROW_FILES
            }.assertFalse(additionalMessage = "add .pointerHoverIcon(icon = PointerIcon.Hand) after the clickable") {
                val isClickable = it.text.contains(".clickable(") ||
                    it.text.contains(".combinedClickable(")

                isClickable && !it.text.contains("pointerHoverIcon(")
            }
    }

    private companion object {
        val ARROW_FILES = setOf(
            "DraggableTab",
            "NotekeaChoiceRow",
            "NotekeaListItem",
            "NotekeaPalette",
            "NotekeaPaletteItem",
            "NotekeaSectionHeader",
            "NotekeaTreeItem",
            "SettingsSidebar"
        )
    }
}
