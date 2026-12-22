package app.notekea.editor.presentation.model

/**
 * The open note's file changed outside while the editor held unsaved text, and the user has not said which stays.
 * [fileText] is the file as the change was first seen, so a rewrite by the app tells its own conflict from an earlier
 * outside change; null until the file is read, when a save found the change.
 */
data class EditorConflict(val fileText: String? = null)
