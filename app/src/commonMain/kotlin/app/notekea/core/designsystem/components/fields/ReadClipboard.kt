package app.notekea.core.designsystem.components.fields

import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard

/** The clipboard, knowing whether it was read since it was last asked: what a field takes in next was pasted. */
internal class ReadClipboard(private val clipboard: Clipboard) : Clipboard by clipboard {
    private var isRead = false

    override suspend fun getClipEntry(): ClipEntry? {
        isRead = true
        return clipboard.getClipEntry()
    }

    fun takeRead(): Boolean = isRead.also { isRead = false }
}
