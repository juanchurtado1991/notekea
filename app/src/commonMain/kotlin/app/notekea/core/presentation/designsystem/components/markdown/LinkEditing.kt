package app.notekea.core.presentation.designsystem.components.markdown

/**
 * How the links of a drawn Markdown are edited: which addresses have the button ([isEditable]), and what it does, for
 * the link at an index among the text's links like it, and how many of them there are.
 */
class LinkEditing(
    val isEditable: (address: String) -> Boolean,
    val onEdit: (index: Int, count: Int) -> Unit
)
