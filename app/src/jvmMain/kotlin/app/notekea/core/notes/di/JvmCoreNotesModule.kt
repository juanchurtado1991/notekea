package app.notekea.core.notes.di

import app.notekea.core.documents.data.DocumentAwareContentStore
import app.notekea.core.documents.data.TikaDocumentReader
import app.notekea.core.documents.domain.DocumentReader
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
import app.notekea.core.notes.domain.AttachmentStore
import app.notekea.core.notes.domain.FileOpener
import app.notekea.core.notes.domain.FileRevealer
import app.notekea.core.notes.domain.KnownFileOpener
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NoteScanner
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.VaultSettingsWriter
import app.notekea.core.notes.domain.index.VectorIndex
import app.notekea.core.notes.domain.templates.DailyNoteLanguages
import app.notekea.core.platform.data.launchCommand
import app.notekea.core.platform.domain.PlatformConventions
import okio.FileSystem
import org.koin.dsl.module
import java.nio.file.Path

private const val INDEX_FOLDER = "index"

/**
 * Desktop implementations of the ports features share: the real file system through Okio, the system file
 * opener and file manager, and the search indexes on Lucene.
 */
val jvmCoreNotesModule = module {
    // The search indexes, one per vault, in the app data's `index` folder: never inside a vault.
    single<VectorIndex> {
        LuceneVectorIndex(
            indexRoot = Path
                .of(
                    get<PlatformConventions>().appDataDirectory,
                    INDEX_FOLDER
                ).toString(),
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

    // Notes as stored, documents (4.5) as the text read out of them: whoever reads the vault reads both.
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

    single<NoteFileOperations> {
        OkioNoteFileOperations(fileSystem = FileSystem.SYSTEM, dispatchers = get(), locks = get())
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
