package app.notekea.core.platform.data

import kotlinx.coroutines.delay
import okio.Buffer
import okio.BufferedSink
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.buffer
import okio.use
import kotlin.random.Random

private const val ASIDE = ".unread-"
private const val EXTENSION_MARK = '.'
private const val HEX_RADIX = 16
private const val HIDDEN_PREFIX = "."
private const val ID_LENGTH = 8
private const val ID_PADDING = '0'
private const val TEMPORARY_SUFFIX = ".notekea-tmp"
private const val ATTEMPTS = 5
private const val PAUSE_MILLIS = 50L

internal suspend fun FileSystem.writeWhole(
    file: Path,
    content: String,
    beforeMove: (temporary: Path) -> Unit = {}
) = writeWhole(file, Buffer().writeUtf8(content), beforeMove)

internal suspend fun FileSystem.writeWhole(
    file: Path,
    bytes: Buffer,
    beforeMove: (temporary: Path) -> Unit = {}
) = writeWhole(file, beforeMove) { it.writeAll(bytes) }

/** Copies a file that cannot be read beside itself, before another takes its place: moved, it could leave none. */
internal fun FileSystem.setAside(file: Path): Path? {
    if (!exists(file)) return null
    val unread = read(file) { readByteString() }
    val stem = file.name.substringBeforeLast(EXTENSION_MARK)
    val extension = file.name.removePrefix(stem)

    val aside = generateSequence(1) { it + 1 }
        .map { file.resolveSibling("$stem$ASIDE$it$extension") }
        .first { !exists(it) || read(it) { readByteString() } == unread }

    if (!exists(aside)) writeDurably(aside) { it.write(unread) }
    return aside
}

private fun Path.resolveSibling(name: String): Path = parent?.div(name) ?: name.toPath()

/** Writes atomically via a temp file; the move is retried since Windows refuses it while the file is read. */
internal suspend fun FileSystem.writeWhole(
    file: Path,
    beforeMove: (temporary: Path) -> Unit = {},
    write: (BufferedSink) -> Unit
) {
    val temporary = file.resolveSibling(temporaryName())

    try {
        writeDurably(temporary, write)
        beforeMove(temporary)
        retrying { atomicMove(temporary, file) }
    } finally {
        removeLeftover(temporary)
    }
}

private fun FileSystem.removeLeftover(file: Path) {
    try {
        delete(file, false)
    } catch (_: IOException) {
        // The file is as it should be; a locked temporary file stays hidden.
    }
}

internal fun temporaryName(): String {
    val id = Random
        .nextInt()
        .toUInt()
        .toString(radix = HEX_RADIX)
        .padStart(ID_LENGTH, ID_PADDING)

    return HIDDEN_PREFIX + id + TEMPORARY_SUFFIX
}

private fun FileSystem.writeDurably(file: Path, write: (BufferedSink) -> Unit) {
    openReadWrite(file = file, mustCreate = true).use { handle ->
        handle.sink().buffer().use(write)
        handle.flush()
    }
}

/** Tries again what the system refuses while another program holds the file for a moment. */
internal suspend fun <T> retrying(action: () -> T): T {
    repeat(ATTEMPTS - 1) {
        try {
            return action()
        } catch (_: IOException) {
            delay(PAUSE_MILLIS)
        }
    }

    return action()
}
