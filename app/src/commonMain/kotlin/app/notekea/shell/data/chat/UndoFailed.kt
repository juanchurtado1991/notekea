package app.notekea.shell.data.chat

/** A step of Undo that could not be taken back: counted, never swallowed. */
internal class UndoFailed : RuntimeException()
