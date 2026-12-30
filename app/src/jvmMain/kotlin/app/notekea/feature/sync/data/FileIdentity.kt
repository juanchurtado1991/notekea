package app.notekea.feature.sync.data

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.attribute.FileTime
import java.util.concurrent.TimeUnit

/**
 * Which file is at a path, and when the system last saw it change. Programs set the time a file shows, as a copy or a
 * restored backup does; this one is the system's own, and moves then too.
 */
internal data class FileIdentity(val disk: Long, val file: Long, val changed: Long) {
    companion object {
        private const val UNIX = "unix"
        private const val DISK = "dev"
        private const val FILE = "ino"
        private const val CHANGED = "ctime"

        /** None where the system does not tell. */
        fun of(file: File): FileIdentity? = try {
            val path = file.toPath()
            if (UNIX in path.fileSystem.supportedFileAttributeViews()) ofUnix(file) else WindowsFileIdentity.of(file)
        } catch (_: IOException) {
            null
        }

        private fun ofUnix(file: File): FileIdentity {
            val told = Files.readAttributes(
                file.toPath(),
                "$UNIX:$DISK,$FILE,$CHANGED",
                LinkOption.NOFOLLOW_LINKS
            )

            return FileIdentity(
                (told.getValue(DISK) as Number).toLong(),
                (told.getValue(FILE) as Number).toLong(),
                (told.getValue(CHANGED) as FileTime).to(TimeUnit.NANOSECONDS)
            )
        }
    }
}
