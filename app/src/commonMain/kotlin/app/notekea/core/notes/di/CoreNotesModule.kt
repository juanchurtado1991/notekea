package app.notekea.core.notes.di

import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.notes.domain.CreateNoteUseCase
import app.notekea.core.notes.domain.FuzzyMatcher
import app.notekea.core.notes.domain.KeepUnsavedTextUseCase
import app.notekea.core.notes.domain.MarkdownLineStripper
import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.NewNoteDefaults
import app.notekea.core.notes.domain.NoteSections
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.frontmatter.AddTagUseCase
import app.notekea.core.notes.domain.frontmatter.SetPropertyUseCase
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.FindRelatedNotesUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.FindLinkersUseCase
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.PlanLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.core.notes.domain.mentions.LinkMentionUseCase
import app.notekea.core.notes.domain.mentions.MentionFinder
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val coreNotesModule = module {
    single<LinkFinder> { JetBrainsMarkdownLinkFinder() }
    single<MentionFinder> { JetBrainsMarkdownMentionFinder() }
    factoryOf(::LinkMentionUseCase)
    factoryOf(::OutlineFinder)
    factoryOf(::NoteSections)
    factoryOf(::ChunkNoteUseCase)
    factoryOf(::FindRelatedNotesUseCase)
    factoryOf(::FillTemplateUseCase)
    factoryOf(::ApplyLinkUpdatesUseCase)
    factoryOf(::SetPropertyUseCase)
    factoryOf(::AddTagUseCase)
    factoryOf(::FuzzyMatcher)
    factoryOf(::MarkdownLineStripper)
    factoryOf(::NaturalNameComparator)
    singleOf(::NoteTextCache)
    factory { PlanLinkUpdatesUseCase(get(), get(), get()) }
    factoryOf(::FindLinkersUseCase)
    factoryOf(::UpdateLinksAfterRenameUseCase)
    factoryOf(::RenameEntryUseCase)
    factory { NewNoteDefaults(localCalendar = get(), clock = get(), preferences = get()) }
    factoryOf(::CreateNoteUseCase)
    factoryOf(::KeepUnsavedTextUseCase)
}
