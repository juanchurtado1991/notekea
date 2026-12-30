package app.notekea.feature.sync.data

import java.io.File

/** Where a move leaves a file that is not as Git knew it. With a trash, all it replaces goes there, whoever wrote it. */
internal sealed class PersonsVersion {
    /** All that is taken out goes to a trash. */
    open val isReplacing: Boolean = false

    open fun trashOf(path: String): File? = null

    open fun staysInPlace(path: String): Boolean = false

    /** Gives way also where Git's version has no file. */
    open fun isLetGo(path: String): Boolean = false

    data object Beside : PersonsVersion()

    class InTrash(private val trash: File) : PersonsVersion() {
        override val isReplacing: Boolean = true

        override fun trashOf(path: String): File = trash
    }

    class InPlace(private val clashing: Set<String>, private val trash: File) : PersonsVersion() {
        override val isReplacing: Boolean = true

        override fun trashOf(path: String): File = trash

        override fun staysInPlace(path: String): Boolean = path !in clashing

        override fun isLetGo(path: String): Boolean = path in clashing
    }
}
