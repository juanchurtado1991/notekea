package app.notekea.core.presentation.platform

/**
 * What an element does with files dragged from the system's file manager: [onDrop] takes their paths, and [onOver]
 * is told true while a drag carrying files is over it and false once it leaves or ends.
 */
class FileDropHandlers(
    val onDrop: (List<String>) -> Unit,
    val onOver: (Boolean) -> Unit = {}
)
