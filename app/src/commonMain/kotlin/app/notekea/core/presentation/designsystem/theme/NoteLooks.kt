package app.notekea.core.presentation.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * How the open vault's notes look where they are listed: the notes of [dailyFolder] are daily notes and those of
 * [templatesFolder] templates, each with its icon. Paths use `/`. Only the graph colors folders.
 */
@Immutable
data class NoteLooks(
    val dailyFolder: String = "",
    val templatesFolder: String = ""
) {
    /** Whether the note at [path] is in the daily notes' folder; never when they are kept at the vault's root. */
    fun isDaily(path: String): Boolean = dailyFolder.isNotEmpty() &&
        path.startsWith(prefix = dailyFolder + SEPARATOR, ignoreCase = true)

    /** Whether the note at [path] is in the templates' folder; never when that is the vault's root. */
    private fun isTemplate(path: String): Boolean = templatesFolder.isNotEmpty() &&
        path.startsWith(prefix = templatesFolder + SEPARATOR, ignoreCase = true)

    /** The icon of the note at [path]: a calendar for a daily note, a template's, a house for Home at the root. */
    fun iconOf(path: String): ImageVector = when {
        isDaily(path = path) -> NotekeaIcons.Calendar
        isTemplate(path = path) -> NotekeaIcons.Template
        path == HOME -> NotekeaIcons.Home
        else -> NotekeaIcons.Note
    }

    companion object {
        private const val HOME = "Home.md"
        private const val SEPARATOR = "/"
    }
}
