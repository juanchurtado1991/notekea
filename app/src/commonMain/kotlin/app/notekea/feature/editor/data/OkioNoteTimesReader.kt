package app.notekea.feature.editor.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.editor.domain.note.NoteTimes
import app.notekea.feature.editor.domain.note.NoteTimesReader
import kotlin.time.Instant
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path.Companion.toPath

class OkioNoteTimesReader(
    private val fileSystem: FileSystem,
    private val dispatchers: AppDispatchers
) : NoteTimesReader {
    override suspend fun times(vaultPath: String, path: RelativePath): NoteTimes = withContext(dispatchers.io) {
        val metadata = try {
            fileSystem.metadataOrNull(vaultPath.toPath() / path.value)
        } catch (_: IOException) {
            null
        }

        NoteTimes(
            metadata?.createdAtMillis?.let {
                Instant.fromEpochMilliseconds(it)
            },
            metadata?.lastModifiedAtMillis?.let {
                Instant.fromEpochMilliseconds(it)
            }
        )
    }
}
