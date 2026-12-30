package app.notekea.feature.sync.di

import app.notekea.feature.sync.data.JGitRepository
import app.notekea.feature.sync.data.KeyringTokenStore
import app.notekea.feature.sync.data.OkioVaultSizes
import app.notekea.feature.sync.domain.GitRepository
import app.notekea.feature.sync.domain.TokenStore
import app.notekea.feature.sync.domain.VaultSizes
import okio.FileSystem
import org.koin.dsl.module

val jvmSyncModule = module {
    single<GitRepository> { JGitRepository(dispatchers = get(), clock = get(), locks = get(), removals = get()) }
    single<TokenStore> { KeyringTokenStore(dispatchers = get()) }
    single<VaultSizes> { OkioVaultSizes(fileSystem = FileSystem.SYSTEM, dispatchers = get()) }
}
