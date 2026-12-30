package app.notekea.feature.vault.di

import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.feature.vault.data.BundledSampleVault
import app.notekea.feature.vault.data.FileKitFolderPicker
import app.notekea.feature.vault.data.OkioVaultFileSystem
import app.notekea.feature.vault.domain.FolderPicker
import app.notekea.feature.vault.domain.SampleVaultSource
import app.notekea.feature.vault.domain.VaultFileSystem
import okio.FileSystem
import org.koin.dsl.module

val jvmVaultModule = module {
    single<FolderPicker> { FileKitFolderPicker() }

    single<SampleVaultSource> { BundledSampleVault(dispatchers = get()) }

    single<VaultFileSystem> {
        OkioVaultFileSystem(
            fileSystem = FileSystem.SYSTEM,
            dispatchers = get(),
            homeDirectory = get<PlatformConventions>().homeDirectory
        )
    }
}
