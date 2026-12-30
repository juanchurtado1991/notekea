package app.notekea.core.notes.data

import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

fun vaultPath(path: String): Path = VAULT.toPath() / path

fun FileSystem.writeNote(path: String, content: String = "# Note\n") {
    val file = vaultPath(path)
    file.parent?.let { createDirectories(it) }
    write(file) { writeUtf8(content) }
}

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
