package app.notekea.core.notes.di

import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.notes.domain.files.CreateNoteUseCase
import app.notekea.core.notes.domain.files.NaturalNameComparator
import app.notekea.core.notes.domain.files.RenameEntryUseCase
import app.notekea.core.notes.domain.frontmatter.AddTagUseCase
import app.notekea.core.notes.domain.frontmatter.SetPropertyUseCase
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.FindRelatedNotesUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.FindLinkersUseCase
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.PlanLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.core.notes.domain.match.FuzzyMatcher
import app.notekea.core.notes.domain.mentions.LinkMentionUseCase
import app.notekea.core.notes.domain.mentions.MentionFinder
import app.notekea.core.notes.domain.properties.NewNoteDefaults
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.notes.domain.text.KeepUnsavedTextUseCase
import app.notekea.core.notes.domain.text.MarkdownLineStripper
import app.notekea.core.notes.domain.text.NoteSections
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.notes.domain.text.OutlineFinder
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
