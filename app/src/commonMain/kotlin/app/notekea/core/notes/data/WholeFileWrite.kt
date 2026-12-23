package app.notekea.core.notes.data

import kotlinx.coroutines.delay
import okio.Buffer
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.use
import kotlin.random.Random

private const val HEX_RADIX = 16
private const val HIDDEN_PREFIX = "."
private const val ID_LENGTH = 8
private const val ID_PADDING = '0'
private const val TEMPORARY_SUFFIX = ".notekea-tmp"
private const val MOVE_ATTEMPTS = 5
private const val MOVE_PAUSE_MILLIS = 50L

/**
 * [file] made [content], whole or not at all: a hidden temporary file reaches the disk, goes through [beforeMove] and
 * replaces [file] atomically, retried as Windows refuses it while [file] is read. On failure it throws and [file] is
 * unchanged.
 */
internal suspend fun FileSystem.writeWhole(
    file: Path,
    content: String,
    beforeMove: (temporary: Path) -> Unit = {}
) = writeWhole(file, Buffer().writeUtf8(content), beforeMove)

/** [writeWhole] for a file that is no text, its [bytes] taken. */
internal suspend fun FileSystem.writeWhole(
    file: Path,
    bytes: Buffer,
    beforeMove: (temporary: Path) -> Unit = {}
) {
    val temporary = file.parent?.div(temporaryName())
        ?: throw IOException("$file has no folder to be written in")

    try {
        writeDurably(temporary, bytes)
        beforeMove(temporary)
        moveRetrying(temporary, file)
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

/** Random, so two files saved at once never share one. */
private fun temporaryName(): String {
    val id = Random
        .nextInt()
        .toUInt()
        .toString(radix = HEX_RADIX)
        .padStart(ID_LENGTH, ID_PADDING)

    return HIDDEN_PREFIX + id + TEMPORARY_SUFFIX
}

private fun FileSystem.writeDurably(file: Path, bytes: Buffer) {
    openReadWrite(file = file, mustCreate = true).use { handle ->
        handle.write(0L, bytes, bytes.size)
        handle.flush()
    }
}

private suspend fun FileSystem.moveRetrying(source: Path, target: Path) {
    repeat(MOVE_ATTEMPTS - 1) {
        try {
            atomicMove(source, target)
            return
        } catch (_: IOException) {
            delay(MOVE_PAUSE_MILLIS)
        }
    }

    atomicMove(source, target)
}
