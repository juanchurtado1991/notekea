package app.notekea.feature.tree.di

import app.notekea.core.notes.data.JvmSystemTrash
import app.notekea.core.platform.data.runCommand
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.feature.tree.data.DirectoryWatcherFileWatcher
import app.notekea.feature.tree.data.OkioNoteMetadataReader
import app.notekea.feature.tree.data.RecordedTrash
import app.notekea.feature.tree.data.SystemFirstTrash
import app.notekea.feature.tree.data.VaultFolderTrash
import app.notekea.feature.tree.domain.files.Trash
import app.notekea.feature.tree.domain.watch.FileWatcher
import app.notekea.feature.tree.domain.watch.NoteMetadataReader
import app.notekea.feature.tree.domain.watch.SharedFileWatcher
import okio.FileSystem
import org.koin.dsl.bind
import org.koin.dsl.module

val jvmTreeModule = module {
    single {
        SharedFileWatcher(watcher = DirectoryWatcherFileWatcher(dispatchers = get()))
    } bind FileWatcher::class

    single<NoteMetadataReader> {
        OkioNoteMetadataReader(fileSystem = FileSystem.SYSTEM, dispatchers = get())
    }

    single<Trash> {
        val systemTrash = JvmSystemTrash(
            operatingSystem = get<PlatformConventions>().operatingSystem,
            runCommand = ::runCommand
        )

        val trash = SystemFirstTrash(
            moveToSystemTrash = systemTrash::moveToTrash,
            fileSystem = FileSystem.SYSTEM,
            vaultTrash = VaultFolderTrash(fileSystem = FileSystem.SYSTEM, dispatchers = get(), locks = get()),
            dispatchers = get(),
            locks = get()
        )

        RecordedTrash(trash = trash, removals = get(), dispatchers = get())
    }
}
