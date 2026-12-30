package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notekea.core.notes.domain.RelativePath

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
