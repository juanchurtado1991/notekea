package app.notekea.feature.sync.data

import java.io.File

/** Where a move leaves a file that is not as Git knew it. */
internal sealed class PersonsVersion {
    open fun trashOf(path: String): File? = null

    open fun staysInPlace(path: String): Boolean = false

    /** Gives way also where Git's version has no file. */
    open fun isLetGo(path: String): Boolean = false

    data object Beside : PersonsVersion()

    class InTrash(private val trash: File) : PersonsVersion() {
        override fun trashOf(path: String): File = trash
    }

    class InPlace(private val clashing: Set<String>, private val trash: File) : PersonsVersion() {
        override fun trashOf(path: String): File? = trash.takeIf { path in clashing }

        override fun staysInPlace(path: String): Boolean = path !in clashing

        override fun isLetGo(path: String): Boolean = path in clashing
    }
}
