package app.notekea.tree.di

import app.notekea.core.notes.data.JvmSystemTrash
import app.notekea.core.platform.data.launchCommand
import app.notekea.core.platform.data.runCommand
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.tree.data.DirectoryWatcherFileWatcher
import app.notekea.tree.data.OkioNoteMetadataReader
import app.notekea.tree.data.ProcessFileRevealer
import app.notekea.tree.data.SystemFirstTrash
import app.notekea.tree.data.VaultFolderTrash
import app.notekea.tree.domain.FileRevealer
import app.notekea.tree.domain.FileWatcher
import app.notekea.tree.domain.NoteMetadataReader
import app.notekea.tree.domain.SharedFileWatcher
import app.notekea.tree.domain.Trash
import okio.FileSystem
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * Desktop implementations of the tree's ports: native change events, the system file manager and the system
 * trash, with the vault's `.trash` folder as fallback.
 */
val jvmTreeModule = module {
    single<FileRevealer> {
        ProcessFileRevealer(
            operatingSystem = get<PlatformConventions>().operatingSystem,
            runCommand = ::launchCommand,
            dispatchers = get()
        )
    }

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

        SystemFirstTrash(
            moveToSystemTrash = systemTrash::moveToTrash,
            vaultTrash = VaultFolderTrash(fileSystem = FileSystem.SYSTEM, dispatchers = get(), locks = get()),
            dispatchers = get(),
            locks = get()
        )
    }
}
