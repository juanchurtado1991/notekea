package app.notekea.feature.sync.presentation

sealed interface SyncStatusEffect {
    data object OpenSettings : SyncStatusEffect
}
