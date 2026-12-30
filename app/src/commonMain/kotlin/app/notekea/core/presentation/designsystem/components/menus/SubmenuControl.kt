package app.notekea.core.presentation.designsystem.components.menus

internal class SubmenuControl(
    val isOpen: Boolean,
    val hasKeyboard: Boolean,
    val onHover: () -> Unit,
    val onEnter: () -> Unit,
    val onLeave: () -> Unit
) {
    companion object {
        val NONE = SubmenuControl(
            false,
            false,
            {},
            {},
            {}
        )
    }
}
