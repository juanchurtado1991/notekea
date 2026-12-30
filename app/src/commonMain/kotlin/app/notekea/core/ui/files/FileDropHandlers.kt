package app.notekea.core.ui.files

class FileDropHandlers(val onDrop: (List<String>) -> Unit, val onOver: (Boolean) -> Unit = {})
