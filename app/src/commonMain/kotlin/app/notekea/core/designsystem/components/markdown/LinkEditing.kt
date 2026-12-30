package app.notekea.core.designsystem.components.markdown

class LinkEditing(val isEditable: (address: String) -> Boolean, val onEdit: (index: Int, count: Int) -> Unit)
