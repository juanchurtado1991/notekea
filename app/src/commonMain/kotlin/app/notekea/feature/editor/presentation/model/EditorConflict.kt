package app.notekea.feature.editor.presentation.model

/** [fileText] is the file when first seen changed, so an app rewrite tells its conflict from an earlier one. */
data class EditorConflict(val fileText: String? = null)
