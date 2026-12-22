package app.notekea.core.platform.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class ResolvePlatformConventionsUseCaseTest {
    @Test
    fun `linux honors XDG_DATA_HOME and ignores a trailing slash`() {
        val conventions = resolve(
            LINUX_NAME,
            LINUX_HOME,
            mapOf(XDG_DATA_HOME_VARIABLE to "/data/ana/")
        )

        assertEquals("/data/ana/notekea", conventions.appDataDirectory)
    }

    @Test
    fun `linux uses ctrl, ctrl+o, ctrl+q, f2, delete and cancel first with the default data home`() {
        val conventions = resolve(LINUX_NAME, LINUX_HOME)

        assertEquals(
            expectedConventions(
                OperatingSystem.LINUX,
                ShortcutModifier.CONTROL,
                Shortcut(ShortcutKey.Q, setOf(ShortcutModifier.CONTROL)),
                Shortcut(ShortcutKey.F2, emptySet()),
                Shortcut(ShortcutKey.ENTER, emptySet()),
                Shortcut(ShortcutKey.DELETE, emptySet()),
                DialogButtonOrder.CANCEL_THEN_PRIMARY,
                "/home/ana/.local/share/notekea",
                LINUX_HOME
            ),
            conventions
        )
    }

    @Test
    fun `linux treats a blank XDG_DATA_HOME as unset`() {
        val conventions = resolve(
            LINUX_NAME,
            LINUX_HOME,
            mapOf(XDG_DATA_HOME_VARIABLE to "  ")
        )

        assertEquals(
            "/home/ana/.local/share/notekea",
            conventions.appDataDirectory
        )
    }

    @Test
    fun `macos uses cmd, cmd+o, cmd+q, enter, cmd+backspace, cancel first and application support`() {
        val conventions = resolve(MACOS_NAME, MACOS_HOME)

        assertEquals(
            expectedConventions(
                OperatingSystem.MACOS,
                ShortcutModifier.COMMAND,
                Shortcut(ShortcutKey.Q, setOf(ShortcutModifier.COMMAND)),
                Shortcut(ShortcutKey.ENTER, emptySet()),
                Shortcut(
                    ShortcutKey.DOWN,
                    setOf(ShortcutModifier.COMMAND)
                ),
                Shortcut(
                    ShortcutKey.BACKSPACE,
                    setOf(ShortcutModifier.COMMAND)
                ),
                DialogButtonOrder.CANCEL_THEN_PRIMARY,
                "/Users/ana/Library/Application Support/Notekea",
                MACOS_HOME
            ),
            conventions
        )
    }

    @Test
    fun `operating system names are detected case-insensitively`() {
        val detected = listOf(
            MACOS_NAME,
            "Darwin",
            WINDOWS_NAME,
            "WINDOWS SERVER 2022",
            LINUX_NAME,
            "FreeBSD",
            "SomethingNew"
        ).map { resolve(it, LINUX_HOME).operatingSystem }

        assertEquals(
            listOf(
                OperatingSystem.MACOS,
                OperatingSystem.MACOS,
                OperatingSystem.WINDOWS,
                OperatingSystem.WINDOWS,
                OperatingSystem.LINUX,
                OperatingSystem.LINUX,
                OperatingSystem.LINUX
            ),
            detected
        )
    }

    @Test
    fun `windows falls back to the roaming folder when APPDATA is missing`() {
        val conventions = resolve(WINDOWS_NAME, WINDOWS_HOME)

        assertEquals(
            "C:\\Users\\ana\\AppData\\Roaming\\Notekea",
            conventions.appDataDirectory
        )
    }

    @Test
    fun `windows uses ctrl, ctrl+o, alt+f4, f2, delete, primary first and APPDATA`() {
        val conventions = resolve(
            WINDOWS_NAME,
            WINDOWS_HOME,
            mapOf(APP_DATA_VARIABLE to "D:\\Profiles\\ana\\Roaming\\")
        )

        assertEquals(
            expectedConventions(
                OperatingSystem.WINDOWS,
                ShortcutModifier.CONTROL,
                Shortcut(ShortcutKey.F4, setOf(ShortcutModifier.ALT)),
                Shortcut(ShortcutKey.F2, emptySet()),
                Shortcut(ShortcutKey.ENTER, emptySet()),
                Shortcut(ShortcutKey.DELETE, emptySet()),
                DialogButtonOrder.PRIMARY_THEN_CANCEL,
                "D:\\Profiles\\ana\\Roaming\\Notekea",
                WINDOWS_HOME
            ),
            conventions
        )
    }

    /** The conventions of an operating system: what differs is given, every other shortcut uses [primary]. */
    private fun expectedConventions(
        operatingSystem: OperatingSystem,
        primary: ShortcutModifier,
        quit: Shortcut,
        rename: Shortcut,
        open: Shortcut,
        delete: Shortcut,
        buttonOrder: DialogButtonOrder,
        appDataDirectory: String,
        homeDirectory: String
    ): PlatformConventions = PlatformConventions(
        operatingSystem,
        primary,
        primary.with(ShortcutKey.O),
        quit,
        primary.with(ShortcutKey.N),
        rename,
        open,
        delete,
        primary.with(ShortcutKey.BACKSLASH),
        primary.with(ShortcutKey.S),
        primary.with(ShortcutKey.F),
        primary.with(ShortcutKey.E),
        primary.with(ShortcutKey.P),
        primary.withShift(ShortcutKey.F),
        primary.with(ShortcutKey.ENTER),
        primary.with(ShortcutKey.B),
        primary.with(ShortcutKey.I),
        primary.with(ShortcutKey.K),
        primary.withShift(ShortcutKey.K),
        primary.with(ShortcutKey.V),
        primary.withShift(ShortcutKey.BACKSLASH),
        primary.withShift(ShortcutKey.O),
        primary.with(ShortcutKey.L),
        primary.with(ShortcutKey.D),
        Shortcut(
            ShortcutKey.LEFT,
            setOf(primary, ShortcutModifier.ALT)
        ),
        Shortcut(
            ShortcutKey.RIGHT,
            setOf(primary, ShortcutModifier.ALT)
        ),
        primary.with(ShortcutKey.W),
        primary.withShift(ShortcutKey.W),
        Shortcut(ShortcutKey.TAB, CONTROL),
        Shortcut(
            ShortcutKey.TAB,
            CONTROL + ShortcutModifier.SHIFT
        ),
        primary.withShift(ShortcutKey.D),
        primary.with(ShortcutKey.T),
        primary.withShift(ShortcutKey.B),
        DIGITS.map { primary.with(it) },
        buttonOrder,
        appDataDirectory,
        homeDirectory,
        Shortcut(key = ShortcutKey.BACKSPACE, modifiers = emptySet())
            .takeIf { operatingSystem == OperatingSystem.MACOS }
    )

    private fun ShortcutModifier.with(key: ShortcutKey) = Shortcut(
        key,
        setOf(this)
    )

    private fun ShortcutModifier.withShift(key: ShortcutKey) = Shortcut(
        key,
        setOf(this, ShortcutModifier.SHIFT)
    )

    private fun resolve(
        operatingSystemName: String,
        userHome: String,
        environmentVariables: Map<String, String> = emptyMap()
    ): PlatformConventions = ResolvePlatformConventionsUseCase(
        FakeSystemEnvironment(
            operatingSystemName,
            userHome,
            environmentVariables
        )
    ).invoke()

    companion object {
        private val CONTROL = setOf(ShortcutModifier.CONTROL)
        private val DIGITS = listOf(
            ShortcutKey.DIGIT_1,
            ShortcutKey.DIGIT_2,
            ShortcutKey.DIGIT_3,
            ShortcutKey.DIGIT_4,
            ShortcutKey.DIGIT_5,
            ShortcutKey.DIGIT_6,
            ShortcutKey.DIGIT_7,
            ShortcutKey.DIGIT_8,
            ShortcutKey.DIGIT_9
        )
        private const val APP_DATA_VARIABLE = "APPDATA"
        private const val LINUX_HOME = "/home/ana"
        private const val LINUX_NAME = "Linux"
        private const val MACOS_HOME = "/Users/ana"
        private const val MACOS_NAME = "Mac OS X"
        private const val WINDOWS_HOME = "C:\\Users\\ana"
        private const val WINDOWS_NAME = "Windows 11"
        private const val XDG_DATA_HOME_VARIABLE = "XDG_DATA_HOME"
    }
}
