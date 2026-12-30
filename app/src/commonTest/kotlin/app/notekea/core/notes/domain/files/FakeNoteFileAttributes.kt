package app.notekea.core.notes.domain.files

class FakeNoteFileAttributes : NoteFileAttributes {
    val copies = mutableListOf<Pair<String, String>>()
    var onCopy: () -> Unit = {}

    override fun copy(sourcePath: String, targetPath: String) {
        copies += sourcePath to targetPath
        onCopy()
    }
}
