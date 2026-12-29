package app.notekea.clips.di

import app.notekea.clips.domain.AutomaticWebUpdate
import app.notekea.clips.domain.ClipSectionUseCase
import app.notekea.clips.domain.ClipWebPageUseCase
import app.notekea.clips.domain.DescribeSectionUseCase
import app.notekea.clips.domain.FindSectionUseCase
import app.notekea.clips.domain.SectionRanker
import app.notekea.clips.domain.SupportCheck
import app.notekea.clips.domain.UpdateWebSourcesUseCase
import app.notekea.clips.domain.WebClipWriter
import app.notekea.clips.domain.WebSourceNotes
import app.notekea.clips.domain.WebSourceSearch
import app.notekea.clips.presentation.ClipViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Web clips: a page the user named, clipped with notes the article backs. */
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
