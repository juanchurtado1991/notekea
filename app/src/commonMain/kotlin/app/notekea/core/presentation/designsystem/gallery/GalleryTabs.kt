package app.notekea.core.presentation.designsystem.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaCard
import app.notekea.core.presentation.designsystem.components.NotekeaGridCard
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.attachments.NotekeaAttachmentImage
import app.notekea.core.presentation.designsystem.components.attachments.NotekeaDocumentCard
import app.notekea.core.presentation.designsystem.components.attachments.NotekeaEmbedNotice
import app.notekea.core.presentation.designsystem.components.attachments.NotekeaEmbeddedNote
import app.notekea.core.presentation.designsystem.components.attachments.NotekeaFileChip
import app.notekea.core.presentation.designsystem.components.attachments.NotekeaMissingFile
import app.notekea.core.presentation.designsystem.components.feedback.EmptyState
import app.notekea.core.presentation.designsystem.components.feedback.ErrorBanner
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressBar
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressIndicator
import app.notekea.core.presentation.designsystem.components.feedback.StatusIndicator
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolRail
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolRailItem
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolbarGroups
import app.notekea.core.presentation.designsystem.components.layout.StatusBarItem
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPalette
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPaletteItem
import app.notekea.core.presentation.designsystem.components.tabs.NotekeaTab
import app.notekea.core.presentation.designsystem.components.tabs.NotekeaTabRow
import app.notekea.core.presentation.designsystem.components.tabs.NotekeaTabStrip
import app.notekea.core.presentation.designsystem.components.tabs.NotekeaTabStripItem
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

@Composable
internal fun TabsSection() {
    var selectedTab by remember { mutableIntStateOf(0) }

    NotekeaTabRow(selectedTab) {
        SAMPLE_TABS.forEachIndexed { index, label ->
            NotekeaTab(
                label,
                selectedTab == index,
                { selectedTab = index },
                badgeCount = BADGE_SAMPLE_COUNT.takeIf { index == BADGE_TAB_INDEX }
            )
        }
    }
}

/**
 * Document tabs above a pane, a tool rail, grid cards and a toolbar: the workspace's pieces.
 */
@Composable
internal fun DocumentTabsSection() {
    var documents by remember { mutableStateOf(SAMPLE_DOCUMENTS) }

    var selectedDocument by remember { mutableIntStateOf(0) }

    fun reorder(from: Int, to: Int) {
        documents = documents.toMutableList().apply {
            add(to, removeAt(from))
        }

        selectedDocument = to
    }

    NotekeaTabStrip(
        documents.map {
            NotekeaTabStripItem(it, it, NotekeaIcons.Note)
        },
        selectedDocument.coerceAtMost(documents.lastIndex),
        true,
        DOCUMENT_CLOSE,
        { selectedDocument = it },
        { closed ->
            documents = documents.filterIndexed { index, _ -> index != closed }
        },
        { _, _ -> },
        { from, to -> reorder(from, to) }
    )

    Row(horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingM)) {
        NotekeaToolRail(
            SAMPLE_DOCUMENTS.map {
                NotekeaToolRailItem(NotekeaIcons.Note, it, {})
            },
            RAIL_LABEL,
            Modifier.height(RAIL_HEIGHT_DP.dp)
        )

        SAMPLE_DOCUMENTS.take(n = 2).forEach { name ->
            Box(Modifier.width(GRID_CARD_WIDTH_DP.dp)) {
                NotekeaGridCard(name, NotekeaIcons.Note, {})
            }
        }
    }

    NotekeaToolbarGroups(
        listOf(
            {
                SAMPLE_DOCUMENTS.forEach {
                    NotekeaIconButton(NotekeaIcons.Note, it, {})
                }
            },
            { NotekeaIconButton(NotekeaIcons.More, DOCUMENT_CLOSE, {}) }
        )
    )
}

/** The palette inside a card instead of over the window; arrows move the selection, Enter and Esc do nothing here. */
@Composable
internal fun PaletteSection() {
    var query by remember { mutableStateOf("") }

    var selected by remember { mutableIntStateOf(0) }

    NotekeaCard {
        Box(Modifier.fillMaxWidth().height(PALETTE_HEIGHT_DP.dp)) {
            NotekeaPalette(
                query,
                { query = it },
                SAMPLE_PLACEHOLDER,
                { selected = (selected + it).mod(PALETTE_RESULTS.size) },
                {},
                { query = "" }
            ) {
                PALETTE_RESULTS.forEachIndexed { index, (title, folder) ->
                    NotekeaPaletteItem(
                        title,
                        { selected = index },
                        selected = index == selected,
                        supportingText = folder
                    )
                }
            }
        }
    }
}

@Composable
internal fun FeedbackSection() {
    Row {
        StatusBarItem(STATUS_INDEXED, {}, indicator = StatusIndicator.ACTIVE)
        StatusBarItem(STATUS_MODEL, {})
        StatusBarItem(STATUS_SYNC, {}, indicator = StatusIndicator.ERROR)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NotekeaProgressIndicator(PROGRESS_LABEL)
        Text(PROGRESS_LABEL, style = MaterialTheme.typography.bodySmall)
    }

    NotekeaProgressBar(
        fraction = PROGRESS_FRACTION,
        label = PROGRESS_LABEL,
        modifier = Modifier.width(PROGRESS_WIDTH_DP.dp)
    )

    ErrorBanner(
        SAMPLE_ERROR,
        onDismiss = {},
        action = {
            NotekeaButton(
                BUTTON_LOAD_THEIRS,
                {},
                style = NotekeaButtonStyle.SECONDARY
            )
        }
    )

    EmptyState(
        EMPTY_TITLE,
        EMPTY_MESSAGE,
        action = { NotekeaButton(BUTTON_NEW_NOTE, {}) }
    )
}

@Composable
internal fun AttachmentsSection() {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        NotekeaAttachmentImage(
            ImageBitmap(SAMPLE_IMAGE_WIDTH, SAMPLE_IMAGE_HEIGHT),
            null
        )

        NotekeaFileChip(SAMPLE_FILE, SAMPLE_FILE_HINT, {})

        NotekeaDocumentCard(
            SAMPLE_FILE,
            SAMPLE_FILE_HINT,
            ImageBitmap(SAMPLE_PAGE_WIDTH, SAMPLE_PAGE_HEIGHT),
            {}
        )

        NotekeaEmbeddedNote(
            SAMPLE_EMBEDDED_NOTE,
            SAMPLE_EMBEDDED_NOTE_HINT,
            {}
        ) { Text(SAMPLE_EMBEDDED_NOTE_TEXT, style = MaterialTheme.typography.bodyLarge) }

        NotekeaEmbedNotice(
            SAMPLE_EMBED_MISSING_TITLE,
            SAMPLE_EMBED_MISSING,
            actionLabel = SAMPLE_EMBED_CREATE
        )

        NotekeaEmbedNotice(
            SAMPLE_EMBEDDED_NOTE,
            SAMPLE_EMBED_CIRCULAR,
            isWarning = true
        )

        NotekeaMissingFile(
            SAMPLE_MISSING,
            SAMPLE_MISSING_PATH,
            SAMPLE_LOCATE,
            {
            }
        )
    }
}
