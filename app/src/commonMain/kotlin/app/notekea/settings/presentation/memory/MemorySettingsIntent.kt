package app.notekea.settings.presentation.memory

import app.notekea.core.memory.domain.MemoryField

sealed interface MemorySettingsIntent {
    /** The page shows: the memory is read again, as the chat or the person may have changed it. */
    data object OnShown : MemorySettingsIntent

    data object OnToggle : MemorySettingsIntent

    /** Ask before reading the pages a search found, or read them when the web was asked for. */
    data object OnPagesAskToggle : MemorySettingsIntent

    data class OnFieldChange(
        val field: MemoryField,
        val value: String
    ) : MemorySettingsIntent

    /** A learnt line removed, by its [text]. */
    data class OnForget(val text: String) : MemorySettingsIntent

    data object OnForgetAll : MemorySettingsIntent

    data object OnForgetAllConfirm : MemorySettingsIntent

    data object OnForgetAllCancel : MemorySettingsIntent
}
