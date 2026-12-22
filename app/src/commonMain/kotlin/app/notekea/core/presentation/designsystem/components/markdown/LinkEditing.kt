package app.notekea.core.presentation.designsystem.components.markdown

/**
 * How links of drawn Markdown are edited: which addresses get the button ([isEditable]) and what it does, given the
 * link's index among similar links and their count.
 */
class LinkEditing(
    val isEditable: (address: String) -> Boolean,
    val onEdit: (index: Int, count: Int) -> Unit
)
