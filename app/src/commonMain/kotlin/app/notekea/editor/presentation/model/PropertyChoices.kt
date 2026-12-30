package app.notekea.editor.presentation.model

import androidx.compose.runtime.Immutable
import app.notekea.core.preferences.domain.CustomProperty

@Immutable
data class PropertyChoices(val keys: List<String> = emptyList(), val custom: List<CustomProperty> = emptyList())
