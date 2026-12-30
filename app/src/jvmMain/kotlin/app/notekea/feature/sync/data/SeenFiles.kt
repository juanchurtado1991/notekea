package app.notekea.feature.sync.data

import co.touchlab.kermit.Logger
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.FileTime
import org.eclipse.jgit.lib.ObjectId

/**
 * What the vault's files held when they were last read, so a sync reads only those changed since, not a whole vault of
 * videos. A file as new as the reading itself may still change in the same instant, so it is read again.
 */
internal class SeenFiles(private val gitDir: File) {
    private val logger = Logger.withTag("Sync")
    private val now: FileIdentity?
    private val known: Map<String, Seen>
    private val seen = mutableMapOf<String, Seen>()

    init {
        val clock = File(gitDir, CLOCK)
        val before = FileIdentity.of(clock)
        now = tick(clock)
        known = if (isTold(before, now)) read() else emptyMap()
    }

    /** [reading] is how Git would read it, as the same bytes may be stored with other line ends. */
    fun blobOf(path: String, identity: FileIdentity, reading: String): ObjectId? {
        val found = known[path]?.takeIf { it.identity == identity && it.reading == reading } ?: return null
        seen[path] = found
        return found.blob
    }

    fun remember(
        path: String,
        identity: FileIdentity,
        reading: String,
        blob: ObjectId
    ) {
        val isOlder =
            now != null && identity.disk == now.disk && identity.changed < now.changed
        if (isOlder && NEW_LINE !in path) seen[path] = Seen(identity, reading, blob)
    }

    fun save() {
        if (seen == known) return

        try {
            val whole = File(gitDir, NEW_FILE)
            whole.writeText(seen.entries.joinToString(NEW_LINE) { (path, file) -> lineOf(path, file) })
            Files.move(whole.toPath(), File(gitDir, FILE).toPath(), StandardCopyOption.ATOMIC_MOVE)
        } catch (exception: IOException) {
            logger.w(exception) { "What was read is not remembered: it is read again the next time" }
        }
    }

    // Written with an old time each time: a system whose own time follows it, or stands still, tells nothing.
    private fun tick(clock: File): FileIdentity? = try {
        clock.writeText(CLOCK)
        Files.setLastModifiedTime(clock.toPath(), FileTime.fromMillis(0))
        FileIdentity.of(clock)
    } catch (_: IOException) {
        null
    }

    private fun isTold(before: FileIdentity?, now: FileIdentity?): Boolean =
        before != null && now != null && before.file == now.file && before.changed < now.changed

    private fun read(): Map<String, Seen> = try {
        File(gitDir, FILE).readLines().mapNotNull(::seenOf).toMap()
    } catch (_: IOException) {
        emptyMap()
    }

    private fun lineOf(path: String, file: Seen): String = listOf(
        file.identity.disk,
        file.identity.file,
        file.identity.changed,
        file.reading,
        file.blob.name,
        path
    ).joinToString(SEPARATOR)

    private fun seenOf(line: String): Pair<String, Seen>? {
        val parts = line.split(SEPARATOR, limit = PARTS)
        val numbers = parts.take(NUMBERS).mapNotNull(String::toLongOrNull)
        if (parts.size < PARTS || numbers.size < NUMBERS) return null

        val (reading, blob, path) = parts.drop(NUMBERS)
        if (!ObjectId.isId(blob)) return null
        val (disk, file, changed) = numbers
        return path to Seen(FileIdentity(disk, file, changed), reading, ObjectId.fromString(blob))
    }

    private data class Seen(val identity: FileIdentity, val reading: String, val blob: ObjectId)

    private companion object {
        const val FILE = "notekea-seen"
        const val NEW_FILE = "notekea-seen.tmp"
        const val CLOCK = "notekea-clock"
        const val NEW_LINE = "\n"
        const val SEPARATOR = " "
        const val NUMBERS = 3
        const val PARTS = 6
    }
}
