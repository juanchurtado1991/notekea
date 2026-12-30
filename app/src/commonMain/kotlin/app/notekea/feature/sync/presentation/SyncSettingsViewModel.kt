package app.notekea.feature.sync.presentation

import app.notekea.core.common.Outcome
import app.notekea.core.ui.mvi.BaseViewModel
import app.notekea.feature.sync.domain.RemoteAddress
import app.notekea.feature.sync.domain.SyncError
import app.notekea.feature.sync.domain.SyncSettingsStore
import app.notekea.feature.sync.domain.TokenStore
import app.notekea.feature.sync.domain.VaultSizes
import app.notekea.feature.sync.domain.VaultSync
import app.notekea.feature.sync.domain.VaultSyncs
import co.touchlab.kermit.Severity

class SyncSettingsViewModel(
    engines: VaultSyncs,
    private val settingsStore: SyncSettingsStore,
    private val tokens: TokenStore,
    private val sizes: VaultSizes,
    vaultPath: String?
) : BaseViewModel<SyncSettingsState, SyncSettingsIntent, Nothing>(SyncSettingsState(vaultPath != null)) {
    private val vault = vaultPath
    private val engine: VaultSync? = vaultPath?.let { engines.of(it) }

    init {
        val engine = engine

        if (vault != null && engine != null) {
            launchLogged(FAILED_MESSAGE, Severity.Warn) { load(vault) }

            launchLogged(FAILED_MESSAGE, Severity.Warn) {
                val bytes = sizes.bytesOf(vault)
                reduce { it.copy(vaultBytes = bytes) }
            }

            launchLogged(FAILED_MESSAGE, Severity.Warn) {
                engine.status.collect { s ->
                    reduce { it.copy(status = s) }
                }
            }
        }
    }

    override fun handleIntent(intent: SyncSettingsIntent) {
        when (intent) {
            is SyncSettingsIntent.OnUrlChange -> reduce { it.copy(url = intent.url, error = null) }

            is SyncSettingsIntent.OnTokenChange -> reduce {
                it.copy(token = intent.token, error = null)
            }

            SyncSettingsIntent.OnAutoToggle -> change { it.copy(isAuto = !it.isAuto) }

            is SyncSettingsIntent.OnIntervalChoose -> change {
                it.copy(intervalMinutes = intent.minutes)
            }

            SyncSettingsIntent.OnConnect -> connect()

            SyncSettingsIntent.OnSyncNow -> engine?.let {
                launchLogged(FAILED_MESSAGE, Severity.Warn) { it.syncNow() }
            }

            SyncSettingsIntent.OnDisconnect -> disconnect()
        }
    }

    private suspend fun load(vaultPath: String) {
        val settings = settingsStore.read(vaultPath) ?: return
        val hasToken = tokens.read(remoteUrl = settings.remoteUrl) != null

        reduce {
            it.copy(
                url = settings.remoteUrl,
                isAuto = settings.isAuto,
                intervalMinutes = settings.intervalMinutes,
                isConnected = true,
                hasToken = hasToken,
                isTokenUnkept = tokens.isUnkept(settings.remoteUrl)
            )
        }
    }

    private fun connect() {
        val engine = engine ?: return
        val current = state.value

        if (!RemoteAddress.isAddress(current.url)) {
            return reduce { it.copy(error = SyncError.BadAddress) }
        }

        reduce { it.copy(isBusy = true, error = null) }

        launchGuarded(::connectFailed) {
            val remote = RemoteAddress.of(current.url, current.token)
            val connected = engine.connect(remote, current.isAuto, current.intervalMinutes)
            val hasToken = tokens.read(remoteUrl = remote.url) != null

            reduce {
                it.copy(
                    url = remote.url,
                    isBusy = false,
                    token = "",
                    hasToken = hasToken,
                    isTokenUnkept = tokens.isUnkept(remote.url),
                    isConnected = connected is Outcome.Success || it.isConnected,
                    error = connected.errorOrNull()
                )
            }
        }
    }

    private fun connectFailed(thrown: Throwable) {
        logger.w(thrown) { FAILED_MESSAGE }
        reduce { it.copy(isBusy = false) }
    }

    private fun change(transform: (SyncSettingsState) -> SyncSettingsState) {
        reduce(transform)
        val engine = engine ?: return
        val current = state.value
        if (!current.isConnected) return

        launchLogged(FAILED_MESSAGE, Severity.Warn) {
            // A typed address counts only once Connect is clicked.
            val saved = vault?.let { settingsStore.read(it) } ?: return@launchLogged

            engine.change(saved.copy(isAuto = current.isAuto, intervalMinutes = current.intervalMinutes))
        }
    }

    private fun disconnect() {
        val engine = engine ?: return

        launchLogged(FAILED_MESSAGE, Severity.Warn) {
            engine.disconnect()
            reduce { SyncSettingsState(true, vaultBytes = it.vaultBytes) }
        }
    }

    private companion object {
        const val FAILED_MESSAGE = "Sync settings failed"
    }
}
