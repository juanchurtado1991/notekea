package app.notekea.vault.presentation.welcome

import app.notekea.core.domain.Outcome
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.vault.domain.FakeVaultImporter
import app.notekea.vault.domain.VaultFixture
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle

/** The welcome screen over [fixture], once its start is done; a sample vault copied fills its folder. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.welcomeOver(
    fixture: VaultFixture,
    preferences: AppPreferences = AppPreferences(),
    importer: FakeVaultImporter = FakeVaultImporter()
): WelcomeViewModel {
    val viewModel = WelcomeViewModel(
        WelcomePreviewData.platformConventions,
        fixture.createVault,
        fixture.getRecentVaults,
        fixture.locateVault,
        fixture.openVault,
        fixture.folderPicker,
        fixture.removeRecentVault,
        fixture.restoreLastVault,
        fixture.fileSystem,
        FakeAppPreferencesStore(preferences),
        { folder ->
            fixture.fileSystem.filled += folder
            Outcome.Success(Unit)
        },
        fixture.importVault(importer)
    )

    advanceUntilIdle()

    return viewModel
}
