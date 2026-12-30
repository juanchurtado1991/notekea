package app.notekea.feature.clips.data.browser

import co.touchlab.kermit.Logger
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.BasicFileAttributes
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.io.path.name

/** A profile's name starts with the process number of the Notekea that made it, so another one running leaves it. */
internal class BrowserProfiles(private val folder: Path) {
    private val logger = Logger.withTag(LOG_TAG)

    // Closed here and still held: their owner runs, so by their name alone nobody would delete them until it ends.
    private val left = ConcurrentHashMap.newKeySet<String>()

    fun make(): BrowserProfile {
        Files.createDirectories(folder)
        val path = Files.createTempDirectory(folder, "${ProcessHandle.current().pid()}$PID_END")
        return BrowserProfile(path, this)
    }

    fun delete(profile: Path) {
        val until = System.nanoTime() + TimeUnit.SECONDS.toNanos(HELD_SECONDS)
        var problem = problemDeleting(profile)

        while (problem != null && System.nanoTime() < until) {
            Thread.sleep(TRY_MILLIS)
            problem = problemDeleting(profile)
        }

        if (problem == null) return
        left += profile.name
        logger.w { "A browser's profile stays until the next one starts: $problem" }
    }

    fun sweep() {
        folder.toFile().listFiles().orEmpty().map { it.toPath() }.forEach { profile ->
            if (profile.name !in left && isOwned(profile)) return@forEach
            val problem = problemDeleting(profile)
            if (problem == null) left -= profile.name else logger.w { "A profile left earlier is still held: $problem" }
        }
    }

    /** The kinds of failure only: their messages hold paths of this computer. */
    @OptIn(ExperimentalPathApi::class)
    private fun problemDeleting(profile: Path): String? = try {
        profile.deleteRecursively()
        null
    } catch (exception: IOException) {
        (listOf(exception) + exception.suppressed).mapNotNull { it::class.simpleName }.distinct().joinToString()
    }

    // A process number is reused, so one started after the profile is not its owner; unknown start counts as owner.
    private fun isOwned(profile: Path): Boolean {
        val number = profile.name.substringBefore(PID_END).toLongOrNull() ?: return false
        val owner = ProcessHandle.of(number).orElse(null) ?: return false
        val started = owner.info().startInstant().orElse(null) ?: return true

        return try {
            val made = Files.readAttributes(profile, BasicFileAttributes::class.java).creationTime()
            !started.isAfter(made.toInstant())
        } catch (_: IOException) {
            // Its owner deleted it meanwhile.
            true
        }
    }

    private companion object {
        const val LOG_TAG = "BrowserProfiles"
        const val PID_END = "-"

        // Windows holds the files of an ended program for a few seconds.
        const val HELD_SECONDS = 5L
        const val TRY_MILLIS = 50L
    }
}
