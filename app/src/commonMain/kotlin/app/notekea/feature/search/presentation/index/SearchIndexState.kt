package app.notekea.feature.search.presentation.index

import app.notekea.core.common.time.ElapsedTime
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.feature.search.domain.index.IndexProgress
import kotlin.time.Duration

data class SearchIndexState(
    val isRunning: Boolean = false,
    val progress: IndexProgress? = null,
    val remaining: Duration? = null,
    val readyNotes: Int? = null,
    val lastRun: ElapsedTime? = null,
    val took: Duration? = null,
    val error: IndexRunError? = null,
    val isFirstRun: Boolean = false,
    val isNoticeDismissed: Boolean = false,
    val isDetailsOpen: Boolean = false
) {
    val isReady: Boolean
        get() = !isRunning && readyNotes != null

    val showsNotice: Boolean
        get() =
            isRunning &&
                isFirstRun &&
                !isNoticeDismissed &&
                (progress?.total ?: 0) >= NOTICE_MIN_NOTES

    val fraction: Float
        get() = progress?.let {
            if (it.total == 0) 1f else it.done.toFloat() / it.total
        } ?: 0f

    companion object {
        const val NOTICE_MIN_NOTES = 100
    }
}
