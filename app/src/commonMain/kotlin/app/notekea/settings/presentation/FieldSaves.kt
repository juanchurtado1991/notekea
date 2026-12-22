package app.notekea.settings.presentation

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/**
 * The fields of a settings page saved a moment after they change. Each waits for its own pause, so typing in one never
 * drops another's save.
 */
internal class FieldSaves<F> {
    private val jobs = mutableMapOf<F, Job>()

    /** [save] once [field] rests, in place of the save it was waiting for; [launch] starts it. */
    fun schedule(
        field: F,
        launch: (block: suspend () -> Unit) -> Job,
        save: suspend () -> Unit
    ) {
        jobs[field]?.cancel()

        jobs[field] = launch {
            delay(PAUSE)
            save()
        }
    }

    fun cancelAll() = jobs.values.forEach { it.cancel() }

    /**
     * Taken as a load starts and asked as it ends: the fields that load must not write over, waiting to be saved then
     * or changed while it ran.
     */
    fun keptSinceNow(): () -> Set<F> {
        val before = jobs.toMap()
        val unsaved = before.filterValues { it.isActive }.keys

        return {
            unsaved + jobs.keys.filter { jobs[it] !== before[it] }
        }
    }

    private companion object {
        val PAUSE = 600.milliseconds
    }
}
