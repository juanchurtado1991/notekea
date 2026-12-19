package app.notekea.chat.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.context.WorkContext
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.chat.presentation.model.ChatState
import app.notekea.chat.presentation.view.ChatAttachedFile
import app.notekea.chat.presentation.view.ChatDropZone
import app.notekea.chat.presentation.view.ChatMemoryRing
import app.notekea.chat.presentation.view.ChatMessages
import app.notekea.chat.presentation.view.ChatModelLabel
import app.notekea.chat.presentation.view.ChatNotice
import app.notekea.chat.presentation.view.ChatWorkChips
import app.notekea.chat.presentation.view.LocalVaultFolders
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.llm.domain.ModelTier
import app.notekea.core.presentation.designsystem.components.fields.NotekeaPromptField
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuArea
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuState
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuButton
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.platform.FileDropHandlers
import app.notekea.core.presentation.platform.LocalFileDrop
import app.notekea.resources.Res
import app.notekea.resources.chat_clear
import app.notekea.resources.chat_compact
import app.notekea.resources.chat_copy
import app.notekea.resources.chat_index_wait
import app.notekea.resources.chat_more
import app.notekea.resources.chat_placeholder
import app.notekea.resources.chat_scope_folder
import app.notekea.resources.chat_scope_label
import app.notekea.resources.chat_scope_note
import app.notekea.resources.chat_scope_vault
import app.notekea.resources.chat_send
import app.notekea.resources.chat_stop
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_WIDTH_DP = 320

// The ring's room at the end of the row under the field: the ring in its middle, as far from the model as from the
// edge.
private const val RING_SLOT_DP = 36
private const val PREVIEW_HEIGHT_DP = 560

/**
 * The side panel's Chat (3.3, design A): the scope and the history's menu above the conversation, the question field
 * below it, which [inputFocus] gives the keyboard to (`Mod+L`). Without a model it offers Settings → AI model.
 */
@Composable
fun ChatPanel(
    state: ChatState,
    onIntent: (ChatIntent) -> Unit,
    inputFocus: FocusRequester,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) { onIntent(ChatIntent.OnShown) }

    val isReady = state.model == ModelReadiness.READY

    // A file dragged onto the chat is taken whole by it (`ChatAttaching`), the panel saying so while it is over it.
    val fileDrop = LocalFileDrop.current(
        FileDropHandlers(
            onDrop = { onIntent(ChatIntent.OnFilesDrop(paths = it)) },
            onOver = { onIntent(ChatIntent.OnDropOver(isOver = it)) }
        )
    )

    Box(modifier = modifier.fillMaxSize().then(other = if (isReady) fileDrop else Modifier)) {
        ChatColumn(state = state, onIntent = onIntent, inputFocus = inputFocus, isReady = isReady)

        ChatDropZone(
            isOver = isReady && state.isDropping,
            isLanding = state.isReading
        )
    }
}

@Composable
private fun ChatColumn(
    state: ChatState,
    onIntent: (ChatIntent) -> Unit,
    inputFocus: FocusRequester,
    isReady: Boolean
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (isReady) {
            ChatHeader(
                scope = state.scope,
                hasEntries = state.entries.isNotEmpty(),
                isCompacting = state.isCompacting,
                onIntent = onIntent,
                noteName = state.noteName,
                folderName = state.folderName
            )
        }

        // A model that failed in a turn leaves the turns shown, so the failed one's Retry can ask again.
        val isShown = isReady || state.model == ModelReadiness.FAILED

        Box(modifier = Modifier.weight(weight = 1f).fillMaxWidth()) {
            if (isShown && state.entries.isNotEmpty()) {
                CompositionLocalProvider(LocalVaultFolders provides state.folders) {
                    ChatMessages(entries = state.entries, onIntent = onIntent)
                }
            } else {
                ChatNotice(
                    status = state.model,
                    onModelSettingsOpen = { onIntent(ChatIntent.OnModelSettingsOpen) }
                )
            }
        }

        if (isReady) {
            Column(modifier = Modifier.padding(all = NotekeaDimensions.SpacingS)) {
                ChatAttachedFile(
                    onRemove = { onIntent(ChatIntent.OnAttachedRemove) },
                    onAsk = { onIntent(ChatIntent.OnAttachedAsk(request = it)) },
                    isReading = state.isReading,
                    attached = state.attached,
                    problem = state.attachProblem,
                    language = state.entries.lastOrNull()?.language
                )

                ChatContext(
                    isIndexReady = state.isIndexReady,
                    isPlaceShared = state.isPlaceShared,
                    isSelectedHidden = state.isSelectedHidden,
                    onIntent = onIntent,
                    working = state.working
                )

                ChatInput(
                    question = state.question,
                    isRunning = state.isAnswering,
                    canSend = state.canSend,
                    onIntent = onIntent,
                    inputFocus = inputFocus
                )

                ChatModelUsage(
                    usage = state.contextUsage,
                    isCompacting = state.isCompacting,
                    tier = state.tier
                )
            }
        }
    }
}

/** The scope picker and the history's menu: a token of an answer leaves them as they are. */
@Composable
private fun ChatHeader(
    scope: ChatScope,
    hasEntries: Boolean,
    isCompacting: Boolean,
    onIntent: (ChatIntent) -> Unit,
    noteName: String?,
    folderName: String?
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(
            horizontal = NotekeaDimensions.SpacingM,
            vertical = NotekeaDimensions.SpacingXs
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScopePicker(
            scope = scope,
            onSelect = { onIntent(ChatIntent.OnScopeSelect(scope = it)) },
            noteName = noteName,
            folderName = folderName,
            modifier = Modifier.weight(weight = 1f)
        )

        NotekeaMenuButton(
            icon = NotekeaIcons.More,
            label = stringResource(resource = Res.string.chat_more),
            sections = listOf(
                listOf(
                    NotekeaMenuItem(
                        label = stringResource(resource = Res.string.chat_copy),
                        onClick = { onIntent(ChatIntent.OnCopyChat) },
                        icon = NotekeaIcons.ChatCopy,
                        enabled = hasEntries
                    ),
                    NotekeaMenuItem(
                        label = stringResource(resource = Res.string.chat_compact),
                        onClick = { onIntent(ChatIntent.OnCompact) },
                        icon = NotekeaIcons.ChatCompact,
                        enabled = hasEntries && !isCompacting
                    )
                ),
                listOf(
                    NotekeaMenuItem(
                        label = stringResource(resource = Res.string.chat_clear),
                        onClick = { onIntent(ChatIntent.OnClearHistory) },
                        icon = NotekeaIcons.ChatClear,
                        isDestructive = true,
                        enabled = hasEntries
                    )
                )
            ),
            takesFocus = false
        )
    }
}

/** "Ask: Whole vault ▾": the notes a question is asked of; the open note and its folder when there is one. */
@Composable
private fun ScopePicker(
    scope: ChatScope,
    onSelect: (ChatScope) -> Unit,
    noteName: String?,
    folderName: String?,
    modifier: Modifier = Modifier
) {
    val menu = remember { NotekeaContextMenuState() }

    val below = with(LocalDensity.current) {
        Offset(
            x = 0f,
            y = NotekeaDimensions.CompactControlSize.toPx()
        )
    }

    val note = noteName?.let { stringResource(Res.string.chat_scope_note, it) }
    val folder = folderName?.let { stringResource(Res.string.chat_scope_folder, it) }
    val vault = stringResource(resource = Res.string.chat_scope_vault)

    val choices = listOfNotNull(
        ChatScope.VAULT to vault,
        note?.let {
            ChatScope.NOTE to it
        },
        folder?.let {
            ChatScope.FOLDER to it
        }
    )

    val shown = choices.firstOrNull { it.first == scope }?.second ?: vault

    NotekeaContextMenuArea(
        sections = listOf(
            choices.map { (choice, label) ->
                NotekeaMenuItem(
                    label = label,
                    onClick = { onSelect(choice) },
                    isChecked = choice == scope
                )
            }
        ),
        modifier = modifier,
        state = menu,
        takesFocus = false
    ) {
        Row(
            modifier = Modifier
                .pointerHoverIcon(icon = PointerIcon.Hand)
                .clickable(role = Role.DropdownList) { menu.open(at = below) }
                .padding(vertical = NotekeaDimensions.SpacingXs),
            horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(resource = Res.string.chat_scope_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = shown,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Icon(
                imageVector = NotekeaIcons.Dropdown,
                contentDescription = null,
                modifier = Modifier.size(size = NotekeaDimensions.IconSize),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/** Why a question waits for the index, and where the person is, shared with the model as chips. */
@Composable
private fun ChatContext(
    isIndexReady: Boolean,
    isPlaceShared: Boolean,
    isSelectedHidden: Boolean,
    onIntent: (ChatIntent) -> Unit,
    working: WorkContext?
) {
    if (!isIndexReady) {
        Text(
            text = stringResource(resource = Res.string.chat_index_wait),
            modifier = Modifier.padding(bottom = NotekeaDimensions.SpacingXs),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (working != null) {
        ChatWorkChips(
            working = working,
            isPlaceShared = isPlaceShared,
            isSelectedHidden = isSelectedHidden,
            onShare = { onIntent(ChatIntent.OnWorkShare) },
            onRemove = { onIntent(ChatIntent.OnWorkRemove(part = it)) }
        )
    }
}

@Composable
private fun ChatInput(
    question: String,
    isRunning: Boolean,
    canSend: Boolean,
    onIntent: (ChatIntent) -> Unit,
    inputFocus: FocusRequester
) {
    NotekeaPromptField(
        value = question,
        onValueChange = { onIntent(ChatIntent.OnQuestionChange(text = it)) },
        placeholder = stringResource(resource = Res.string.chat_placeholder),
        sendLabel = stringResource(resource = Res.string.chat_send),
        stopLabel = stringResource(resource = Res.string.chat_stop),
        isRunning = isRunning,
        canSend = canSend,
        onSend = { onIntent(ChatIntent.OnSend) },
        onStop = { onIntent(ChatIntent.OnStop) },
        modifier = Modifier.focusRequester(focusRequester = inputFocus)
    )
}

/**
 * Under the field, at its right as in Claude Code: the model ([tier]), then the chat's memory ([usage]), centered in
 * height on the model and in width between the model's end and the field's.
 */
@Composable
private fun ChatModelUsage(usage: Float, isCompacting: Boolean, tier: ModelTier?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(intrinsicSize = IntrinsicSize.Min)
            .padding(top = NotekeaDimensions.SpacingXs),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        tier?.let { ChatModelLabel(tier = it) }

        Box(
            modifier = Modifier.fillMaxHeight().width(width = RING_SLOT_DP.dp),
            contentAlignment = Alignment.Center
        ) {
            // The model's own inner padding to the left: centered on what is seen, not on its box.
            ChatMemoryRing(
                usage = usage,
                isCompacting = isCompacting,
                modifier = Modifier.offset(x = -NotekeaDimensions.SpacingXs)
            )
        }
    }
}

@Preview
@Composable
private fun ChatPanelPreview() {
    NotekeaPreviewThemes {
        Box(
            modifier = Modifier.size(width = PREVIEW_WIDTH_DP.dp, height = PREVIEW_HEIGHT_DP.dp)
        ) {
            ChatPanel(
                state = ChatPreviewData.state,
                onIntent = {},
                inputFocus = remember { FocusRequester() }
            )
        }
    }
}
