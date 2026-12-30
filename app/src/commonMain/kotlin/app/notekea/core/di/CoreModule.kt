package app.notekea.core.di

import app.notekea.core.appearance.data.SettingsAppearanceStore
import app.notekea.core.appearance.data.SettingsUiZoomStore
import app.notekea.core.appearance.data.SettingsWindowBoundsStore
import app.notekea.core.appearance.domain.AppearanceStore
import app.notekea.core.appearance.domain.UiZoomStore
import app.notekea.core.appearance.domain.WindowBoundsStore
import app.notekea.core.common.files.ValidateFileNameUseCase
import app.notekea.core.common.time.DescribeElapsedTimeUseCase
import app.notekea.core.notes.data.SettingsPropertyPreferencesStore
import app.notekea.core.notes.domain.properties.PropertyPreferencesStore
import app.notekea.core.preferences.data.SettingsAppPreferencesStore
import app.notekea.core.preferences.data.SettingsWebUpdateLog
import app.notekea.core.preferences.domain.AppPreferencesStore
import app.notekea.core.preferences.domain.WebUpdateLog
import app.notekea.core.suggestions.data.SettingsSuggestionPreferencesStore
import app.notekea.core.suggestions.domain.SuggestionPreferencesStore
import app.notekea.core.ui.links.LinkOpeningViewModel
import app.notekea.core.ui.window.WindowBoundsViewModel
import app.notekea.core.ui.zoom.UiZoomViewModel
import app.notekea.core.web.domain.DownloadBrowserUseCase
import app.notekea.core.web.presentation.WebBrowserViewModel
import kotlin.time.Clock
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val coreModule = module {
    single<Clock> { Clock.System }
    factoryOf(::DescribeElapsedTimeUseCase)
    factoryOf(::ValidateFileNameUseCase)

    single<UiZoomStore> { SettingsUiZoomStore(settings = get(), dispatchers = get()) }

    single<AppearanceStore> { SettingsAppearanceStore(settings = get(), dispatchers = get()) }

    single<AppPreferencesStore> {
        SettingsAppPreferencesStore(settings = get(), dispatchers = get())
    }

    single<SuggestionPreferencesStore> {
        SettingsSuggestionPreferencesStore(settings = get(), dispatchers = get())
    }

    single<PropertyPreferencesStore> {
        SettingsPropertyPreferencesStore(settings = get(), dispatchers = get())
    }

    single<WebUpdateLog> { SettingsWebUpdateLog(settings = get(), dispatchers = get()) }

    single<WindowBoundsStore> { SettingsWindowBoundsStore(settings = get(), dispatchers = get()) }

    viewModelOf(::WindowBoundsViewModel)
    viewModelOf(::UiZoomViewModel)
    viewModelOf(::LinkOpeningViewModel)
    viewModelOf(::WebBrowserViewModel)
    factoryOf(::DownloadBrowserUseCase)
}
