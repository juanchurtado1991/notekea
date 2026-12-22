package app.notekea.core.presentation.designsystem.components.menus

/**
 * How a menu row's submenu is driven: [onHover] runs as the pointer reaches the row (or clicks it), [onEnter] when the
 * keyboard goes in and [onLeave] when it comes back.
 */
internal class SubmenuControl(
    val isOpen: Boolean,
    val hasKeyboard: Boolean,
    val onHover: () -> Unit,
    val onEnter: () -> Unit,
    val onLeave: () -> Unit
) {
    companion object {
        /** A submenu row, which opens no submenu of its own. */
        val NONE = SubmenuControl(
            false,
            false,
            {},
            {},
            {}
        )
    }
}
