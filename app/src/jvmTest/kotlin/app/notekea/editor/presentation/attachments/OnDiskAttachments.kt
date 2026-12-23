package app.notekea.editor.presentation.attachments

import app.notekea.core.data.JvmLocalCalendar
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.data.ObsidianVaultSettingsReader
import app.notekea.core.notes.data.OkioAttachmentStore
import app.notekea.core.notes.data.OkioNoteFileOperations
import app.notekea.core.notes.data.OkioNoteScanner
import app.notekea.editor.domain.AttachFileUseCase
import app.notekea.editor.domain.FakeYouTubeDetails
import app.notekea.editor.domain.FilePosters
import okio.FileSystem
import java.nio.file.Path
import kotlin.time.Clock

// The editor's attachments over the real adapters, reading the vault folder [vault] on disk.
fun onDiskAttachments(
    vault: Path,
    dispatchers: AppDispatchers,
    filePosters: FilePosters = FilePosters { _, _ -> null }
): EditorAttachments {
    val store = OkioAttachmentStore(FileSystem.SYSTEM, dispatchers)
    val settings = ObsidianVaultSettingsReader(FileSystem.SYSTEM, dispatchers)

    return EditorAttachments(
        vault.toString(),
        OkioNoteScanner(FileSystem.SYSTEM, dispatchers),
        store,
        settings,
        AttachFileUseCase(
            store,
            settings,
            OkioNoteFileOperations(FileSystem.SYSTEM, dispatchers, NoteLocks()),
            JvmLocalCalendar(),
            Clock.System
        ),
        FakeYouTubeDetails(),
        dispatchers,
        filePosters
    )
}
