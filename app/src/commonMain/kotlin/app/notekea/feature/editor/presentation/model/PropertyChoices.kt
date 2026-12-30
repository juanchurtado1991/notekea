package app.notekea.feature.editor.presentation.model

import androidx.compose.runtime.Immutable
import app.notekea.core.notes.domain.properties.CustomProperty

@Immutable
data class PropertyChoices(val keys: List<String> = emptyList(), val custom: List<CustomProperty> = emptyList())
