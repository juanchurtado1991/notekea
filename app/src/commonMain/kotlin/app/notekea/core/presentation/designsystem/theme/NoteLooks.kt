package app.notekea.core.presentation.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import app.notekea.core.notes.domain.RelativePath

/**
 * How the open vault's notes look where listed: notes of [dailyFolder] are daily notes, those of [templatesFolder]
 * templates, none when that is the vault's root. Paths use `/`.
 */
@Immutable
data class NoteLooks(
    val dailyFolder: String = "",
    val templatesFolder: String = ""
) {
    /** Whether the note at [path] is in the daily notes' folder; never when that is the vault's root. */
    fun isDaily(path: String): Boolean = isIn(dailyFolder, path)

    private fun isIn(folder: String, path: String): Boolean =
        folder.isNotEmpty() && RelativePath(path).isWithinNamed(RelativePath(folder))

    /** The icon of the note at [path]: a calendar for a daily note, a template's, a house for Home at the root. */
    fun iconOf(path: String): ImageVector = when {
        isDaily(path) -> NotekeaIcons.Calendar
        isIn(templatesFolder, path) -> NotekeaIcons.Template
        path == HOME -> NotekeaIcons.Home
        else -> NotekeaIcons.Note
    }

    companion object {
        private const val HOME = "Home.md"
    }
}
