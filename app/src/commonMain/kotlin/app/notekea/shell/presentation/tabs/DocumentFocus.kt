package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notekea.core.notes.domain.RelativePath

/**
 * The passage of a document to show, asked for by a citation, a search result or a related card; [DocumentReveal.count]
 * tells the same passage asked again.
 */
@Stable
internal class DocumentFocus {
    var request by mutableStateOf<DocumentReveal?>(null)
        private set

    fun reveal(path: RelativePath, range: IntRange) {
        request = DocumentReveal(
            path,
            range,
            (request?.count ?: 0) + 1
        )
    }
}
