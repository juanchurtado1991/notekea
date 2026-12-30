package app.notekea.core.presentation.designsystem.components.markdown

class LinkEditing(val isEditable: (address: String) -> Boolean, val onEdit: (index: Int, count: Int) -> Unit)
