package app.notekea.feature.vault.di

import app.notekea.feature.vault.data.SettingsRecentVaultsStore
import app.notekea.feature.vault.domain.CreateVaultUseCase
import app.notekea.feature.vault.domain.ImportVaultUseCase
import app.notekea.feature.vault.domain.LocateVaultUseCase
import app.notekea.feature.vault.domain.OpenVaultUseCase
import app.notekea.feature.vault.domain.recent.GetRecentVaultsUseCase
import app.notekea.feature.vault.domain.recent.RecentVaultsStore
import app.notekea.feature.vault.domain.recent.RemoveRecentVaultUseCase
import app.notekea.feature.vault.domain.recent.RestoreLastVaultUseCase
import app.notekea.feature.vault.presentation.welcome.WelcomeViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val vaultModule = module {
    single<RecentVaultsStore> { SettingsRecentVaultsStore(settings = get(), dispatchers = get()) }
    factoryOf(::CreateVaultUseCase)
    factoryOf(::ImportVaultUseCase)
    factoryOf(::GetRecentVaultsUseCase)
    factoryOf(::LocateVaultUseCase)
    factoryOf(::OpenVaultUseCase)
    factoryOf(::RemoveRecentVaultUseCase)
    factoryOf(::RestoreLastVaultUseCase)
    viewModelOf(::WelcomeViewModel)
}
