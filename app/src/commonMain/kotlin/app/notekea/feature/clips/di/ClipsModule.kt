package app.notekea.feature.clips.di

import app.notekea.feature.clips.domain.clip.ClipWebPageUseCase
import app.notekea.feature.clips.domain.clip.WebClipWriter
import app.notekea.feature.clips.domain.section.ClipSectionUseCase
import app.notekea.feature.clips.domain.section.DescribeSectionUseCase
import app.notekea.feature.clips.domain.section.FindSectionUseCase
import app.notekea.feature.clips.domain.section.SectionRanker
import app.notekea.feature.clips.domain.section.SupportCheck
import app.notekea.feature.clips.domain.section.WebSourceSearch
import app.notekea.feature.clips.domain.update.AutomaticWebUpdate
import app.notekea.feature.clips.domain.update.UpdateWebSourcesUseCase
import app.notekea.feature.clips.domain.update.WebSourceNotes
import app.notekea.feature.clips.presentation.ClipViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val clipsModule = module {
    factoryOf(::SupportCheck)
    factoryOf(::ClipWebPageUseCase)
    factoryOf(::SectionRanker)
    factoryOf(::DescribeSectionUseCase)
    factoryOf(::FindSectionUseCase)
    factoryOf(::ClipSectionUseCase)
    factoryOf(::WebSourceNotes)
    factoryOf(::UpdateWebSourcesUseCase)
    factoryOf(::WebSourceSearch)
    factoryOf(::WebClipWriter)

    viewModel { parameters ->
        ClipViewModel(
            vaultPath = parameters.get(),
            clipWebPage = get(),
            findSection = get(),
            clipSection = get(),
            describeSection = get(),
            updateWebSources = get(),
            webClipWriter = get(),
            localCalendar = get(),
            clock = get(),
            automatic = AutomaticWebUpdate(
                preferences = get(),
                log = get(),
                clock = get(),
                localCalendar = get()
            ),
            pageBrowser = get(),
            dispatchers = get()
        )
    }
}
