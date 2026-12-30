package app.notekea.feature.editor.presentation.attachments

import app.notekea.core.common.AppDispatchers
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.data.ObsidianVaultSettingsReader
import app.notekea.core.notes.data.OkioAttachmentStore
import app.notekea.core.notes.data.OkioNoteFileOperations
import app.notekea.core.notes.data.OkioNoteScanner
import app.notekea.core.platform.data.JvmLocalCalendar
import app.notekea.feature.editor.domain.attachments.AttachFileUseCase
import app.notekea.feature.editor.domain.attachments.FakeYouTubeDetails
import app.notekea.feature.editor.domain.attachments.FilePosters
import java.nio.file.Path
import kotlin.time.Clock
import okio.FileSystem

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
