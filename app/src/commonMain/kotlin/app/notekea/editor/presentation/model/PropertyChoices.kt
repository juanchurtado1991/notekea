package app.notekea.editor.presentation.model

import androidx.compose.runtime.Immutable
import app.notekea.core.preferences.domain.CustomProperty

/** What "Add property" chooses from: the note's property [keys], not offered again, and the [custom] ones made. */
@Immutable
data class PropertyChoices(
    val keys: List<String> = emptyList(),
    val custom: List<CustomProperty> = emptyList()
)
