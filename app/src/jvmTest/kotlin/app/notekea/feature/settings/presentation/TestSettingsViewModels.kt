package app.notekea.feature.settings.presentation

import app.notekea.core.appearance.domain.AppearanceStore
import app.notekea.core.appearance.domain.FakeAppearanceStore
import app.notekea.core.common.Outcome
import app.notekea.core.common.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.FakeModelReadinessSource
import app.notekea.core.logging.domain.FakeLogStore
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.domain.files.FakeFileOpener
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.FakeNoteFileOperations
import app.notekea.core.notes.domain.files.FakeNoteScanner
import app.notekea.core.notes.domain.properties.FakePropertyPreferencesStore
import app.notekea.core.notes.domain.settings.FakeVaultSettingsReader
import app.notekea.core.notes.domain.settings.FakeVaultSettingsWriter
import app.notekea.core.platform.domain.FakeSystemEnvironment
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.suggestions.domain.FakeSuggestionPreferencesStore
import app.notekea.feature.settings.domain.FindSettingUseCase
import app.notekea.feature.settings.domain.GetDiagnosticsUseCase
import app.notekea.feature.settings.domain.GetSystemDetailsUseCase
import app.notekea.feature.settings.domain.update.CheckForUpdatesUseCase
import app.notekea.feature.settings.presentation.about.AboutViewModel
import app.notekea.feature.settings.presentation.about.update.UpdateViewModel
import app.notekea.feature.settings.presentation.appearance.AppearanceViewModel
import app.notekea.feature.settings.presentation.files.FilesSettingsViewModel
import app.notekea.feature.settings.presentation.help.SettingsHelpViewModel
import app.notekea.feature.settings.presentation.memory.MemorySettingsViewModel
import app.notekea.feature.settings.presentation.preferences.PreferencesViewModel
import app.notekea.feature.settings.presentation.properties.PropertySettingsViewModel
import app.notekea.feature.settings.presentation.suggestions.SuggestionSettingsViewModel
import kotlin.time.Clock
import kotlinx.coroutines.flow.emptyFlow

fun testSettingsViewModels(
    appearanceStore: AppearanceStore = FakeAppearanceStore()
): SettingsViewModels = SettingsViewModels(
    AppearanceViewModel(appearanceStore),
    PreferencesViewModel(FakeAppPreferencesStore()),
    FilesSettingsViewModel(
        FakeVaultSettingsReader(),
        FakeVaultSettingsWriter(),
        FakeNoteScanner(),
        FakeLocalCalendar(),
        Clock.System,
        null
    ),
    MemorySettingsViewModel(
        FakeNoteContentStore(),
        FakeNoteFileOperations(),
        { _, _ -> Outcome.Success(Unit) },
        FakeNoteScanner(),
        FakeAppPreferencesStore(),
        FakeLocalCalendar(),
        Clock.System,
        null
    ),
    SuggestionSettingsViewModel(FakeSuggestionPreferencesStore()),
    PropertySettingsViewModel(FakePropertyPreferencesStore()),
    AboutViewModel(
        GetDiagnosticsUseCase(
            GetSystemDetailsUseCase(FakeSystemEnvironment("Linux", "/home/ana")),
            FakeLogStore()
        ),
        GetSystemDetailsUseCase(FakeSystemEnvironment("Linux", "/home/ana")),
        FakeTextClipboard(),
        FakeSystemEnvironment("Linux", "/home/ana"),
        FakeFileOpener()
    ),
    UpdateViewModel(CheckForUpdatesUseCase({ Outcome.Success(null) }, FakeSystemEnvironment("Linux", "/home/ana"))),
    SettingsHelpViewModel(
        { _, _, _ -> emptyFlow() },
        FindSettingUseCase(FakeLlmEngine()),
        FakeModelReadinessSource()
    )
)
