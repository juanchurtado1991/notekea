package app.notekea.core.presentation.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import app.notekea.core.notes.domain.RelativePath

@Immutable
data class NoteLooks(val dailyFolder: String = "", val templatesFolder: String = "") {
    fun isDaily(path: String): Boolean = isIn(dailyFolder, path)

    private fun isIn(folder: String, path: String): Boolean =
        folder.isNotEmpty() && RelativePath(path).isWithinNamed(RelativePath(folder))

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
