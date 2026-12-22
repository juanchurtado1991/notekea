package app.notekea.core.notes.data

import app.notekea.core.notes.domain.NoteFixtures.VAULT
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

/** Where [path] is in the vault of the fixtures. */
fun vaultPath(path: String): Path = VAULT.toPath() / path

/** Writes the note at [path] of the fixtures' vault, its folders made. */
fun FileSystem.writeNote(path: String, content: String = "# Note\n") {
    val file = vaultPath(path)
    file.parent?.let { createDirectories(it) }
    write(file) { writeUtf8(content) }
}

/** This file system refusing its first [times] moves, every move unless told. */
fun FileSystem.refusingMoves(times: Int = Int.MAX_VALUE): FileSystem = MoveRefusingFileSystem(this, times)

private class MoveRefusingFileSystem(delegate: FileSystem, private val times: Int) : ForwardingFileSystem(delegate) {
    private var refused = 0

    override fun atomicMove(source: Path, target: Path) {
        if (refused < times) {
            refused++
            throw IOException("File in use")
        }

        super.atomicMove(source, target)
    }
}
