package app.notekea.sync.di

import app.notekea.sync.data.JGitRepository
import app.notekea.sync.data.KeyringTokenStore
import app.notekea.sync.data.OkioVaultSizes
import app.notekea.sync.domain.GitRepository
import app.notekea.sync.domain.TokenStore
import app.notekea.sync.domain.VaultSizes
import okio.FileSystem
import org.koin.dsl.module

val jvmSyncModule = module {
    single<GitRepository> { JGitRepository(dispatchers = get(), clock = get(), locks = get()) }
    single<TokenStore> { KeyringTokenStore(dispatchers = get()) }
    single<VaultSizes> { OkioVaultSizes(fileSystem = FileSystem.SYSTEM, dispatchers = get()) }
}
