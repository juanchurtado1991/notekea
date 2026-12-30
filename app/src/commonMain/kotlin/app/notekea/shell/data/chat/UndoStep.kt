package app.notekea.shell.data.chat

/** [name] is what the person is told stayed when [takeBack] cannot. */
internal class UndoStep(val name: String, val takeBack: suspend (vaultPath: String) -> Boolean)
