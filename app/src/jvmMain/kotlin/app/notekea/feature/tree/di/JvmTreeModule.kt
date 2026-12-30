package app.notekea.feature.tree.di

import app.notekea.core.notes.data.JvmSystemTrash
import app.notekea.core.platform.data.runCommand
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.feature.tree.data.DirectoryWatcherFileWatcher
import app.notekea.feature.tree.data.OkioNoteMetadataReader
import app.notekea.feature.tree.data.RecordedTrash
import app.notekea.feature.tree.data.SystemFirstTrash
import app.notekea.feature.tree.data.VaultFolderTrash
import app.notekea.feature.tree.data.WindowsTrash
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
        val operatingSystem = get<PlatformConventions>().operatingSystem
        val systemTrash = JvmSystemTrash(operatingSystem = operatingSystem, runCommand = ::runCommand)
        val vaultTrash = VaultFolderTrash(fileSystem = FileSystem.SYSTEM, dispatchers = get(), locks = get())

        val trash = if (operatingSystem == OperatingSystem.WINDOWS) {
            WindowsTrash(
                askWindows = systemTrash::moveToTrash,
                vaultTrash = vaultTrash,
                dispatchers = get(),
                locks = get()
            )
        } else {
            SystemFirstTrash(
                moveToSystemTrash = systemTrash::moveToTrash,
                fileSystem = FileSystem.SYSTEM,
                vaultTrash = vaultTrash,
                dispatchers = get(),
                locks = get()
            )
        }

        RecordedTrash(trash = trash, removals = get())
    }
}
