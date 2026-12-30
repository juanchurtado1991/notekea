package app.notekea.core.notes.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import kotlin.random.Random
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

/**
 * What the app itself moved or put in the trash since the vault's last commit, so a sync asks only about what went
 * without it. Each has a file of its own beside the vault's repository, and only where the vault syncs ([follow]).
 */
class AppRemovals(private val fileSystem: FileSystem, private val dispatchers: AppDispatchers) {
    private val underWay = MutableStateFlow(emptySet<String>())

    fun follow(vaultPath: String) = fileSystem.createDirectories(folderOf(vaultPath))

    fun unfollow(vaultPath: String) = fileSystem.deleteRecursively(folderOf(vaultPath))

    /** Written before [remove], or a sync between the two would ask about what the app is removing. */
    suspend fun <T> recording(
        vaultPath: String,
        path: RelativePath,
        remove: suspend () -> Outcome<T, NotesError>
    ): Outcome<T, NotesError> {
        val name = Random.nextLong().toString()
        val record = folderOf(vaultPath) / name
        underWay.update { it + name }

        return try {
            withContext(dispatchers.io) { write(record, path) }
            val removed = remove()
            if (removed is Outcome.Failure) withContext(NonCancellable + dispatchers.io) { drop(record) }
            removed
        } finally {
            underWay.update { it - name }
        }
    }

    fun of(vaultPath: String): List<AppRemoval> {
        val records = fileSystem.listOrNull(folderOf(vaultPath)).orEmpty()
        val notDone = underWay.value

        return records.mapNotNull { record ->
            read(record)?.let { AppRemoval(it, record, record.name in notDone) }
        }
    }

    /** One that was under way when it was read may have ended after the commit looked at the vault, so it stays. */
    fun forget(removals: List<AppRemoval>) = removals
        .filterNot { it.isUnderWay }
        .forEach { fileSystem.delete(it.record) }

    private fun read(record: Path): RelativePath? = try {
        fileSystem.read(record) { readUtf8() }.takeIf { it.isNotEmpty() }?.let(::RelativePath)
    } catch (_: IOException) {
        null
    }

    private fun write(record: Path, path: RelativePath) {
        try {
            fileSystem.write(record) { writeUtf8(path.value) }
        } catch (_: IOException) {
            // A vault that does not sync; in one that does, a sync asks once more than it needs.
        }
    }

    private fun drop(record: Path) {
        try {
            fileSystem.delete(record)
        } catch (_: IOException) {
            // A record of what is still in the vault counts for nothing.
        }
    }

    private fun folderOf(vaultPath: String): Path = vaultPath.toPath() / REPOSITORY / NAME

    private companion object {
        const val REPOSITORY = ".git"
        const val NAME = "notekea-removed"
    }
}
