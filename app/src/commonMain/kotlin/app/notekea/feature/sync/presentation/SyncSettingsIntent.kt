package app.notekea.feature.sync.presentation

sealed interface SyncSettingsIntent {
    data class OnUrlChange(val url: String) : SyncSettingsIntent

    data class OnTokenChange(val token: String) : SyncSettingsIntent

    data object OnAutoToggle : SyncSettingsIntent

    data class OnIntervalChoose(val minutes: Int) : SyncSettingsIntent

    data object OnConnect : SyncSettingsIntent

    data object OnSyncNow : SyncSettingsIntent

    data object OnDisconnect : SyncSettingsIntent
}
