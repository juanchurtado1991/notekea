package app.notekea.core.presentation.platform

class FileDropHandlers(val onDrop: (List<String>) -> Unit, val onOver: (Boolean) -> Unit = {})
