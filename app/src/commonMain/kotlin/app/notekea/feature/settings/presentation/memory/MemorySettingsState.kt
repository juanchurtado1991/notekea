package app.notekea.feature.settings.presentation.memory

import app.notekea.core.memory.domain.MemoryField
import app.notekea.core.memory.domain.MemoryLine

data class MemorySettingsState(
    val hasVault: Boolean = false,
    val isOn: Boolean = true,
    val asksBeforePages: Boolean = false,
    val fields: Map<MemoryField, String> = emptyMap(),
    val lines: List<MemoryLine> = emptyList(),
    val leftOut: Set<MemoryLine> = emptySet(),
    val folders: List<String> = emptyList(),
    val isForgetting: Boolean = false,
    val hasFailed: Boolean = false
) {
    fun valueOf(field: MemoryField): String = fields[field].orEmpty()
}
