package app.notekea.core.presentation.platform

/**
 * What an element does with files dragged from the system's file manager: [onDrop] takes their paths, and [onOver] says
 * whether a drag with files is over it.
 */
class FileDropHandlers(
    val onDrop: (List<String>) -> Unit,
    val onOver: (Boolean) -> Unit = {}
)
