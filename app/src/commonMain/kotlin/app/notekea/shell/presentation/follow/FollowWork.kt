package app.notekea.shell.presentation.follow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import app.notekea.core.common.files.ChartFile
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.text.OutlineHeading
import app.notekea.core.ui.window.WindowDialog
import app.notekea.feature.chat.domain.context.WorkContext
import app.notekea.feature.chat.domain.context.WorkPlace
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import app.notekea.feature.editor.presentation.viewmodel.EditorViewModel
import app.notekea.shell.presentation.tabs.TabKind
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged

private const val SETTLE_MILLIS = 300L

private val PLACES = mapOf(
    TabKind.NOTE to WorkPlace.NOTE,
    TabKind.FILE to WorkPlace.FILE,
    TabKind.FOLDER to WorkPlace.FOLDER,
    TabKind.GRAPH to WorkPlace.GRAPH,
    TabKind.QUERY to WorkPlace.QUERY,
    TabKind.TASKS to WorkPlace.TASKS,
    TabKind.STUDY to WorkPlace.STUDY,
    TabKind.CHARTS to WorkPlace.CHARTS,
    TabKind.CHART to WorkPlace.CHART,
    TabKind.SUGGESTIONS to WorkPlace.SUGGESTIONS
)

private val SETTINGS = mapOf(
    WindowDialog.SETTINGS to "",
    WindowDialog.AI_MODEL to "AI model",
    WindowDialog.SYNC to "Sync",
    WindowDialog.PROPERTIES to "Properties",
    WindowDialog.SHORTCUTS to "Shortcuts",
    WindowDialog.ABOUT to "About"
)

internal fun workContextOf(
    outline: List<OutlineHeading>,
    cursor: Int,
    kind: TabKind?,
    path: RelativePath?,
    dialog: WindowDialog?,
    selected: String?
): WorkContext? {
    val settings = dialog?.let {
        SETTINGS[it]
    }

    if (settings != null) {
        return WorkContext(WorkPlace.SETTINGS, settings)
    }

    val place = kind?.let {
        PLACES[it]
    } ?: return null

    val isNote = place == WorkPlace.NOTE

    val isView = place !in setOf(WorkPlace.NOTE, WorkPlace.FILE, WorkPlace.FOLDER, WorkPlace.CHART)

    val name = if (isView) {
        ""
    } else {
        path?.let { ChartFile.withoutExtension(it.bare()) }.orEmpty()
    }

    val heading = outline.lastOrNull { it.offset <= cursor }?.text

    val section = heading?.takeIf {
        isNote && it != path?.nameWithoutExtension
    }

    return WorkContext(
        place,
        name,
        section,
        selected
            ?.takeIf {
                isNote && it.isNotBlank()
            }?.take(n = WorkContext.MAX_SELECTED)
    )
}

@OptIn(FlowPreview::class)
@Composable
internal fun FollowWork(
    chat: ChatViewModel,
    editor: EditorViewModel,
    outline: List<OutlineHeading>,
    kind: TabKind?,
    path: RelativePath?,
    dialog: WindowDialog?
) {
    LaunchedEffect(chat, editor, kind, path, dialog, outline) {
        snapshotFlow {
            val selection = editor.buffer.selection

            val selected = editor.buffer.text
                .subSequence(selection.min, selection.max)
                .toString()

            workContextOf(
                outline,
                selection.start,
                kind,
                path,
                dialog,
                selected
            )
        }.debounce(timeoutMillis = SETTLE_MILLIS)
            .distinctUntilChanged()
            .collect { chat.onIntent(ChatIntent.OnWorkChange(it)) }
    }
}
