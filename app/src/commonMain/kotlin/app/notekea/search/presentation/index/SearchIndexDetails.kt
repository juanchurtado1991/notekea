package app.notekea.search.presentation.index

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.domain.time.ElapsedTime
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.elapsedTimeText
import app.notekea.resources.Res
import app.notekea.resources.search_index_error_busy
import app.notekea.resources.search_index_error_model
import app.notekea.resources.search_index_failed
import app.notekea.resources.search_index_last_run
import app.notekea.resources.search_index_less_than_a_minute
import app.notekea.resources.search_index_minutes_left
import app.notekea.resources.search_index_more
import app.notekea.resources.search_index_never
import app.notekea.resources.search_index_progress
import app.notekea.resources.search_index_rebuild
import app.notekea.resources.search_index_skipped
import app.notekea.resources.search_index_skipped_files
import app.notekea.resources.search_index_title
import app.notekea.resources.search_index_too_large
import app.notekea.resources.search_index_too_long
import app.notekea.resources.search_index_took
import app.notekea.resources.search_index_took_minutes
import app.notekea.resources.search_index_took_seconds
import app.notekea.resources.search_index_unreadable
import app.notekea.search.domain.IndexProgress
import app.notekea.search.domain.SkipReason
import app.notekea.search.domain.SkippedNote
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private const val FACT_LABEL_DP = 90
private const val SECONDS_PER_MINUTE = 60
private const val SHOWN_SKIPPED = 5
private const val PREVIEW_TOTAL = 1204
private const val PREVIEW_DONE = 340
private const val PREVIEW_MINUTES = 42
private const val PREVIEW_TOOK_SECONDS = 108

/**
 * The search index's details, in the status bar's popover: while a run goes on its bar, how
 * many notes of how many and the time left; then when the last run was, how long it took, the notes it skipped (the
 * first five, with why) and Rebuild index; why the last run stopped, if it did.
 */
@Composable
internal fun ColumnScope.SearchIndexDetails(
    state: SearchIndexState,
    onIntent: (SearchIndexIntent) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        Text(
            stringResource(Res.string.search_index_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )

        state
            .progress
            ?.takeIf { state.isRunning }
            ?.let { RunProgress(state, it) }

        state.error?.let { ErrorText(it) }

        val never = stringResource(Res.string.search_index_never)

        Fact(
            stringResource(Res.string.search_index_last_run),
            state.lastRun?.let { elapsedTimeText(it) } ?: never
        )

        state.took?.let {
            Fact(stringResource(Res.string.search_index_took), tookText(it))
        }

        Skipped(
            state.progress?.skipped.orEmpty()
        )

        Row {
            Spacer(Modifier.weight(1f))

            NotekeaButton(
                stringResource(Res.string.search_index_rebuild),
                { onIntent(SearchIndexIntent.OnRebuildClick) },
                style = NotekeaButtonStyle.SECONDARY
            )
        }
    }
}

@Composable
private fun RunProgress(state: SearchIndexState, progress: IndexProgress) {
    LinearProgressIndicator(
        { state.fraction },
        Modifier.fillMaxWidth(),
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.surfaceVariant
    )

    val counts = stringResource(
        Res.string.search_index_progress,
        grouped(progress.done),
        grouped(progress.total)
    )

    val left = state
        .remaining
        ?.let {
            " · " + remainingText(it)
        }.orEmpty()

    NotekeaMutedText(
        counts + left,
        maxLines = 1
    )
}

@Composable
private fun ErrorText(error: IndexRunError) {
    val message = when (error) {
        IndexRunError.Model -> stringResource(Res.string.search_index_error_model)
        IndexRunError.Index -> stringResource(Res.string.search_index_error_busy)
    }

    Text(
        message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error
    )
}

/** How many notes were skipped, then the first [SHOWN_SKIPPED] of them with why, and how many more. */
@Composable
private fun Skipped(skipped: List<SkippedNote>) {
    if (skipped.isEmpty()) return

    Fact(
        stringResource(Res.string.search_index_skipped),
        pluralStringResource(
            Res.plurals.search_index_skipped_files,
            skipped.size,
            skipped.size
        )
    )

    skipped.take(n = SHOWN_SKIPPED).forEach {
        NotekeaMutedText(
            "${it.path.value} — ${skipReasonText(it.reason)}",
            maxLines = 1
        )
    }

    val more = skipped.size - SHOWN_SKIPPED

    if (more > 0) {
        NotekeaMutedText(
            pluralStringResource(Res.plurals.search_index_more, more, more),
            maxLines = 1
        )
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Row {
        Text(
            label,
            Modifier.width(FACT_LABEL_DP.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** How long a run took: "1 min 48 s", or "12 s" under a minute. */
@Composable
private fun tookText(took: Duration): String {
    val seconds = took.inWholeSeconds.toInt()
    val minutes = seconds / SECONDS_PER_MINUTE

    return if (minutes == 0) {
        stringResource(Res.string.search_index_took_seconds, seconds)
    } else {
        stringResource(Res.string.search_index_took_minutes, minutes, seconds % SECONDS_PER_MINUTE)
    }
}

/** How long a run has left: "about 2 minutes left", or "less than a minute left". */
@Composable
private fun remainingText(remaining: Duration): String {
    val minutes = remaining.inWholeMinutes.toInt()

    return if (minutes < 1) {
        stringResource(Res.string.search_index_less_than_a_minute)
    } else {
        pluralStringResource(Res.plurals.search_index_minutes_left, minutes, minutes)
    }
}

/** Why a note was skipped, after its path: "larger than 5 MB". */
@Composable
private fun skipReasonText(reason: SkipReason): String = when (reason) {
    SkipReason.TOO_LARGE -> stringResource(Res.string.search_index_too_large)
    SkipReason.UNREADABLE -> stringResource(Res.string.search_index_unreadable)
    SkipReason.TOO_LONG -> stringResource(Res.string.search_index_too_long)
    SkipReason.FAILED -> stringResource(Res.string.search_index_failed)
}

@Preview
@Composable
private fun SearchIndexDetailsPreview() {
    NotekeaPreviewThemes {
        Column {
            SearchIndexDetails(
                SearchIndexState(
                    true,
                    IndexProgress(
                        PREVIEW_TOTAL,
                        PREVIEW_DONE,
                        skipped = listOf(
                            SkippedNote(
                                RelativePath("Huge export.md"),
                                SkipReason.TOO_LARGE
                            )
                        )
                    ),
                    PREVIEW_TOOK_SECONDS.seconds,
                    lastRun = ElapsedTime.Minutes(PREVIEW_MINUTES),
                    took = PREVIEW_TOOK_SECONDS.seconds
                ),
                {}
            )
        }
    }
}
