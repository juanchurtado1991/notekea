package app.notekea.sync.presentation

sealed interface SyncStatusEffect {
    data object OpenSettings : SyncStatusEffect
}
