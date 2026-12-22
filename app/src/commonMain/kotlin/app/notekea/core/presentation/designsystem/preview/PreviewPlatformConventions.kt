package app.notekea.core.presentation.designsystem.preview

import app.notekea.core.platform.domain.DialogButtonOrder
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.Shortcut
import app.notekea.core.platform.domain.ShortcutKey
import app.notekea.core.platform.domain.ShortcutModifier

/** Linux conventions for previews and presentation tests, so every feature shows the same shortcuts and paths. */
object PreviewPlatformConventions {
    private const val APP_DATA = "/home/ana/.local/share/notekea"
    private const val HOME = "/home/ana"

    val linux = PlatformConventions(
        OperatingSystem.LINUX,
        ShortcutModifier.CONTROL,
        Shortcut(
            ShortcutKey.O,
            setOf(ShortcutModifier.CONTROL)
        ),
        Shortcut(ShortcutKey.Q, setOf(ShortcutModifier.CONTROL)),
        Shortcut(
            ShortcutKey.N,
            setOf(ShortcutModifier.CONTROL)
        ),
        Shortcut(ShortcutKey.F2, emptySet()),
        Shortcut(ShortcutKey.ENTER, emptySet()),
        Shortcut(ShortcutKey.DELETE, emptySet()),
        Shortcut(
            ShortcutKey.BACKSLASH,
            setOf(ShortcutModifier.CONTROL)
        ),
        Shortcut(ShortcutKey.S, setOf(ShortcutModifier.CONTROL)),
        Shortcut(ShortcutKey.F, setOf(ShortcutModifier.CONTROL)),
        Shortcut(
            ShortcutKey.E,
            setOf(ShortcutModifier.CONTROL)
        ),
        Shortcut(
            ShortcutKey.P,
            setOf(ShortcutModifier.CONTROL)
        ),
        Shortcut(
            ShortcutKey.F,
            setOf(ShortcutModifier.CONTROL, ShortcutModifier.SHIFT)
        ),
        Shortcut(
            ShortcutKey.ENTER,
            setOf(ShortcutModifier.CONTROL)
        ),
        Shortcut(ShortcutKey.B, setOf(ShortcutModifier.CONTROL)),
        Shortcut(ShortcutKey.I, setOf(ShortcutModifier.CONTROL)),
        Shortcut(
            ShortcutKey.K,
            setOf(ShortcutModifier.CONTROL)
        ),
        Shortcut(
            ShortcutKey.K,
            setOf(ShortcutModifier.CONTROL, ShortcutModifier.SHIFT)
        ),
        Shortcut(ShortcutKey.V, setOf(ShortcutModifier.CONTROL)),
        Shortcut(
            ShortcutKey.BACKSLASH,
            setOf(ShortcutModifier.CONTROL, ShortcutModifier.SHIFT)
        ),
        Shortcut(
            ShortcutKey.O,
            setOf(ShortcutModifier.CONTROL, ShortcutModifier.SHIFT)
        ),
        Shortcut(ShortcutKey.L, setOf(ShortcutModifier.CONTROL)),
        Shortcut(ShortcutKey.D, setOf(ShortcutModifier.CONTROL)),
        Shortcut(
            ShortcutKey.LEFT,
            setOf(ShortcutModifier.CONTROL, ShortcutModifier.ALT)
        ),
        Shortcut(
            ShortcutKey.RIGHT,
            setOf(ShortcutModifier.CONTROL, ShortcutModifier.ALT)
        ),
        Shortcut(
            ShortcutKey.W,
            setOf(ShortcutModifier.CONTROL)
        ),
        Shortcut(
            ShortcutKey.W,
            setOf(ShortcutModifier.CONTROL, ShortcutModifier.SHIFT)
        ),
        Shortcut(
            ShortcutKey.TAB,
            setOf(ShortcutModifier.CONTROL)
        ),
        Shortcut(
            ShortcutKey.TAB,
            setOf(ShortcutModifier.CONTROL, ShortcutModifier.SHIFT)
        ),
        Shortcut(
            ShortcutKey.D,
            setOf(ShortcutModifier.CONTROL, ShortcutModifier.SHIFT)
        ),
        Shortcut(
            ShortcutKey.T,
            setOf(ShortcutModifier.CONTROL)
        ),
        Shortcut(
            ShortcutKey.B,
            setOf(ShortcutModifier.CONTROL, ShortcutModifier.SHIFT)
        ),
        ShortcutKey
            .entries
            .filter {
                it.name.startsWith("DIGIT_") && it != ShortcutKey.DIGIT_0
            }.map { Shortcut(it, setOf(ShortcutModifier.CONTROL)) },
        DialogButtonOrder.CANCEL_THEN_PRIMARY,
        APP_DATA,
        HOME,
        null
    )
}
