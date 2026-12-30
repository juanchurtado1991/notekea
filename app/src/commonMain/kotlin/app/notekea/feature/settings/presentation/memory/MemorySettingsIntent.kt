package app.notekea.feature.settings.presentation.memory

import app.notekea.core.memory.domain.MemoryField
import kotlinx.coroutines.CompletableDeferred

sealed interface MemorySettingsIntent {
    data object OnShown : MemorySettingsIntent

    data object OnToggle : MemorySettingsIntent

    data object OnPagesAskToggle : MemorySettingsIntent

    data class OnFieldCommit(val field: MemoryField, val value: String) : MemorySettingsIntent

    data class OnForget(val text: String) : MemorySettingsIntent

    data object OnForgetAll : MemorySettingsIntent

    data object OnForgetAllConfirm : MemorySettingsIntent

    data object OnForgetAllCancel : MemorySettingsIntent

    data class OnFlushRequest(val done: CompletableDeferred<Unit>) : MemorySettingsIntent
}
