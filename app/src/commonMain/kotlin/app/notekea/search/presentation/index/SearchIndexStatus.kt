package app.notekea.search.presentation.index

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaStatusRing
import app.notekea.core.presentation.designsystem.components.layout.NotekeaStatusLabel
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPopover
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.search_index_indexing
import app.notekea.resources.search_index_ready
import app.notekea.resources.search_index_tooltip
import app.notekea.resources.search_index_unavailable
import app.notekea.search.domain.IndexProgress
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val PERCENT = 100
private const val PREVIEW_READY = 1204
private const val PREVIEW_TOTAL = 4

/**
 * The search index in the status bar: "Indexing · 28 %" with a ring while a run goes
 * on, "1,204 notes ready to search" after it, "Search unavailable" when the model failed, nothing before the vault's
 * first scan. A click opens its details ([SearchIndexDetails]) above it.
 */
@Composable
fun SearchIndexStatus(state: SearchIndexState, onIntent: (SearchIndexIntent) -> Unit) {
    val tooltip = stringResource(Res.string.search_index_tooltip)

    val toggle = { onIntent(SearchIndexIntent.OnDetailsToggle) }

    val ready = state.readyNotes

    Box {
        when {
            state.isRunning && state.progress != null -> {
                NotekeaStatusLabel(
                    stringResource(
                        Res.string.search_index_indexing,
                        (state.fraction * PERCENT).toInt()
                    ),
                    tooltip = tooltip,
                    onClick = toggle,
                    leading = { NotekeaStatusRing(state.fraction) }
                )
            }

            state.error == IndexRunError.Model -> {
                NotekeaStatusLabel(
                    stringResource(Res.string.search_index_unavailable),
                    icon = NotekeaIcons.FeatureAi,
                    tooltip = tooltip,
                    onClick = toggle
                )
            }

            ready != null -> {
                NotekeaStatusLabel(
                    pluralStringResource(
                        Res.plurals.search_index_ready,
                        ready,
                        grouped(ready)
                    ),
                    icon = NotekeaIcons.FeatureAi,
                    tooltip = tooltip,
                    onClick = toggle
                )
            }

            else -> {
                return@Box
            }
        }

        if (state.isDetailsOpen) {
            NotekeaPopover({ onIntent(SearchIndexIntent.OnDetailsDismiss) }) {
                SearchIndexDetails(state, onIntent)
            }
        }
    }
}

@Preview
@Composable
private fun SearchIndexStatusPreview() {
    val running = SearchIndexState(
        true,
        IndexProgress(PREVIEW_TOTAL, 1)
    )

    NotekeaPreviewThemes {
        Column {
            SearchIndexStatus(running, {})
            SearchIndexStatus(SearchIndexState(readyNotes = PREVIEW_READY), {})
        }
    }
}
