package app.notekea.settings.presentation.memory

import app.notekea.core.memory.domain.MemoryField
import app.notekea.core.memory.domain.MemoryLine

/**
 * Settings → Chat memory for the open vault ([hasVault]): the switch ([isOn]), asking before web pages are read, the
 * simple [fields], the [lines] learnt besides them, those the chat is not given as they do not fit ([leftOut]), the
 * [folders] for new notes, Forget everything awaiting confirmation ([isForgetting]), and whether the last change
 * failed.
 */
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
