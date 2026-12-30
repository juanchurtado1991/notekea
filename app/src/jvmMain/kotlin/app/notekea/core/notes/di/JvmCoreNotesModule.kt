package app.notekea.core.notes.di

import app.notekea.core.documents.data.TikaDocumentReader
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.notes.data.AppRemovals
import app.notekea.core.notes.data.RecordedMoves
import app.notekea.core.notes.data.DocumentAwareContentStore
import app.notekea.core.notes.data.LanguageAwareSettingsReader
import app.notekea.core.notes.data.LuceneVectorIndex
import app.notekea.core.notes.data.NioNoteFileAttributes
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.data.ObsidianVaultSettingsReader
import app.notekea.core.notes.data.ObsidianVaultSettingsWriter
import app.notekea.core.notes.data.OkioAttachmentStore
import app.notekea.core.notes.data.OkioNoteContentStore
import app.notekea.core.notes.data.OkioNoteFileOperations
import app.notekea.core.notes.data.OkioNoteScanner
import app.notekea.core.notes.data.ProcessFileOpener
import app.notekea.core.notes.data.ProcessFileRevealer
import app.notekea.core.notes.domain.attachments.AttachmentStore
import app.notekea.core.notes.domain.files.FileOpener
import app.notekea.core.notes.domain.files.FileRevealer
import app.notekea.core.notes.domain.files.KnownFileOpener
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.NoteScanner
import app.notekea.core.notes.domain.index.VectorIndex
import app.notekea.core.notes.domain.settings.VaultSettingsReader
import app.notekea.core.notes.domain.settings.VaultSettingsWriter
import app.notekea.core.notes.domain.templates.DailyNoteLanguages
import app.notekea.core.platform.data.launchCommand
import app.notekea.core.platform.domain.PlatformConventions
import java.nio.file.Path
import okio.FileSystem
import org.koin.dsl.module

private const val INDEX_FOLDER = "index"

val jvmCoreNotesModule = module {
    single<VectorIndex> {
        LuceneVectorIndex(
            indexRoot = Path
                .of(get<PlatformConventions>().appDataDirectory, INDEX_FOLDER)
                .toString(),
            dispatchers = get()
        )
    }

    single<FileRevealer> {
        ProcessFileRevealer(
            operatingSystem = get<PlatformConventions>().operatingSystem,
            runCommand = ::launchCommand,
            dispatchers = get()
        )
    }

    single<FileOpener> {
        val system = ProcessFileOpener(
            operatingSystem = get<PlatformConventions>().operatingSystem,
            runCommand = ::launchCommand,
            dispatchers = get()
        )

        KnownFileOpener(system, get())
    }

    single<DocumentReader> { TikaDocumentReader(dispatchers = get()) }

    single { NoteLocks() }

    single<NoteContentStore> {
        DocumentAwareContentStore(
            notes = OkioNoteContentStore(
                fileSystem = FileSystem.SYSTEM,
                dispatchers = get(),
                attributes = NioNoteFileAttributes(),
                locks = get()
            ),
            documents = get()
        )
    }

    single { AppRemovals(fileSystem = FileSystem.SYSTEM) }

    single<NoteFileOperations> {
        RecordedMoves(
            operations = OkioNoteFileOperations(fileSystem = FileSystem.SYSTEM, dispatchers = get(), locks = get()),
            removals = get(),
            dispatchers = get()
        )
    }

    single<AttachmentStore> {
        OkioAttachmentStore(fileSystem = FileSystem.SYSTEM, dispatchers = get())
    }

    single<VaultSettingsWriter> {
        ObsidianVaultSettingsWriter(fileSystem = FileSystem.SYSTEM, dispatchers = get())
    }

    single<VaultSettingsReader> {
        LanguageAwareSettingsReader(
            settings = ObsidianVaultSettingsReader(fileSystem = FileSystem.SYSTEM, dispatchers = get()),
            noteScanner = get(),
            languages = DailyNoteLanguages(calendarLanguages = get()),
            dispatchers = get()
        )
    }

    single<NoteScanner> { OkioNoteScanner(fileSystem = FileSystem.SYSTEM, dispatchers = get()) }
}
