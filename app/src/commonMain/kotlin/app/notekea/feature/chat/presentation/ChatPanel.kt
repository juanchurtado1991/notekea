package app.notekea.feature.chat.presentation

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
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.fields.NotekeaPromptField
import app.notekea.core.designsystem.components.menus.NotekeaMenuBelow
import app.notekea.core.designsystem.components.menus.NotekeaMenuButton
import app.notekea.core.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.ui.files.FileDropHandlers
import app.notekea.core.ui.files.LocalFileDrop
import app.notekea.core.ui.llm.ChatBetaChip
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.context.WorkContext
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.model.ChatPreviewData
import app.notekea.feature.chat.presentation.model.ChatState
import app.notekea.feature.chat.presentation.view.ChatAttachedFile
import app.notekea.feature.chat.presentation.view.ChatDropZone
import app.notekea.feature.chat.presentation.view.ChatMemoryRing
import app.notekea.feature.chat.presentation.view.ChatMessages
import app.notekea.feature.chat.presentation.view.ChatModelLabel
import app.notekea.feature.chat.presentation.view.ChatNotice
import app.notekea.feature.chat.presentation.view.ChatWarningLine
import app.notekea.feature.chat.presentation.view.ChatWorkChips
import app.notekea.feature.chat.presentation.view.LocalVaultFolders
import app.notekea.resources.Res
import app.notekea.resources.chat_clear
import app.notekea.resources.chat_compact
import app.notekea.resources.chat_copy
import app.notekea.resources.chat_index_wait
import app.notekea.resources.chat_memory_unwritten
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

private const val RING_SLOT_DP = 36
private const val PREVIEW_HEIGHT_DP = 560

@Composable
fun ChatPanel(
    state: ChatState,
    onIntent: (ChatIntent) -> Unit,
    inputFocus: FocusRequester,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) { onIntent(ChatIntent.OnShown) }

    val isReady = state.model == ModelReadiness.READY

    val fileDrop = LocalFileDrop.current(
        FileDropHandlers({ onIntent(ChatIntent.OnFilesDrop(it)) }, { onIntent(ChatIntent.OnDropOver(it)) })
    )

    Box(modifier.fillMaxSize().then(if (isReady) fileDrop else Modifier)) {
        ChatColumn(state, onIntent, inputFocus, isReady)

        ChatDropZone(isReady && state.isDropping, state.isReading)
    }
}

@Composable
private fun ChatColumn(
    state: ChatState,
    onIntent: (ChatIntent) -> Unit,
    inputFocus: FocusRequester,
    isReady: Boolean
) {
    Column(Modifier.fillMaxSize()) {
        if (isReady) {
            ChatHeader(
                state.scope,
                state.entries.isNotEmpty(),
                state.isCompacting,
                onIntent,
                state.noteName,
                state.folderName
            )
        }

        val isShown = isReady || state.model == ModelReadiness.FAILED

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (isShown && state.entries.isNotEmpty()) {
                CompositionLocalProvider(LocalVaultFolders provides state.folders) {
                    ChatMessages(state.entries, onIntent)
                }
            } else {
                ChatNotice(state.model, { onIntent(ChatIntent.OnModelSettingsOpen) })
            }
        }

        if (isReady) {
            Column(Modifier.padding(NotekeaDimensions.SpacingS)) {
                if (state.isMemoryUnwritten) ChatWarningLine(stringResource(Res.string.chat_memory_unwritten))

                ChatAttachedFile(
                    { onIntent(ChatIntent.OnAttachedRemove) },
                    { onIntent(ChatIntent.OnAttachedAsk(it)) },
                    state.isReading,
                    state.attached,
                    state.attachProblem,
                    state.entries.lastOrNull()?.language
                )

                ChatContext(
                    state.isIndexReady,
                    state.isPlaceShared,
                    state.isSelectedHidden,
                    onIntent,
                    state.working
                )

                ChatInput(
                    state.question,
                    state.isAnswering,
                    state.canSend,
                    onIntent,
                    inputFocus
                )

                ChatModelUsage(
                    state.contextUsage,
                    state.isCompacting,
                    state.tier
                )
            }
        }
    }
}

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
        Modifier.fillMaxWidth().padding(NotekeaDimensions.SpacingM, NotekeaDimensions.SpacingXs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScopePicker(
            scope,
            { onIntent(ChatIntent.OnScopeSelect(it)) },
            noteName,
            folderName,
            Modifier.weight(1f)
        )

        ChatBetaChip()

        NotekeaMenuButton(
            NotekeaIcons.More,
            stringResource(Res.string.chat_more),
            listOf(
                listOf(
                    NotekeaMenuItem(
                        stringResource(Res.string.chat_copy),
                        { onIntent(ChatIntent.OnCopyChat) },
                        NotekeaIcons.ChatCopy,
                        enabled = hasEntries
                    ),
                    NotekeaMenuItem(
                        stringResource(Res.string.chat_compact),
                        { onIntent(ChatIntent.OnCompact) },
                        NotekeaIcons.ChatCompact,
                        enabled = hasEntries && !isCompacting
                    )
                ),
                listOf(
                    NotekeaMenuItem(
                        stringResource(Res.string.chat_clear),
                        { onIntent(ChatIntent.OnClearHistory) },
                        NotekeaIcons.ChatClear,
                        isDestructive = true,
                        enabled = hasEntries
                    )
                )
            ),
            takesFocus = false
        )
    }
}

@Composable
private fun ScopePicker(
    scope: ChatScope,
    onSelect: (ChatScope) -> Unit,
    noteName: String?,
    folderName: String?,
    modifier: Modifier = Modifier
) {
    val note = noteName?.let { stringResource(Res.string.chat_scope_note, it) }
    val folder = folderName?.let { stringResource(Res.string.chat_scope_folder, it) }
    val vault = stringResource(Res.string.chat_scope_vault)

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

    NotekeaMenuBelow(
        listOf(
            choices.map { (choice, label) ->
                NotekeaMenuItem(
                    label,
                    { onSelect(choice) },
                    isChecked = choice == scope
                )
            }
        ),
        NotekeaDimensions.CompactControlSize,
        modifier,
        false
    ) { open ->
        Row(
            Modifier
                .pointerHoverIcon(icon = PointerIcon.Hand)
                .clickable(role = Role.DropdownList, onClick = open)
                .padding(vertical = NotekeaDimensions.SpacingXs),
            Arrangement.spacedBy(NotekeaDimensions.SpacingXs),
            Alignment.CenterVertically
        ) {
            Text(
                stringResource(Res.string.chat_scope_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                shown,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Icon(
                NotekeaIcons.Dropdown,
                null,
                Modifier.size(NotekeaDimensions.IconSize),
                MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun ChatContext(
    isIndexReady: Boolean,
    isPlaceShared: Boolean,
    isSelectedHidden: Boolean,
    onIntent: (ChatIntent) -> Unit,
    working: WorkContext?
) {
    if (!isIndexReady) {
        NotekeaMutedText(
            stringResource(Res.string.chat_index_wait),
            Modifier.padding(bottom = NotekeaDimensions.SpacingXs)
        )
    }

    if (working != null) {
        ChatWorkChips(
            working,
            isPlaceShared,
            isSelectedHidden,
            { onIntent(ChatIntent.OnWorkShare) },
            { onIntent(ChatIntent.OnWorkRemove(it)) }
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
        question,
        { onIntent(ChatIntent.OnQuestionChange(it)) },
        stringResource(Res.string.chat_placeholder),
        stringResource(Res.string.chat_send),
        stringResource(Res.string.chat_stop),
        isRunning,
        canSend,
        { onIntent(ChatIntent.OnSend) },
        { onIntent(ChatIntent.OnStop) },
        Modifier.focusRequester(inputFocus),
        onPaste = { onIntent(ChatIntent.OnPaste(it)) }
    )
}

@Composable
private fun ChatModelUsage(usage: Float, isCompacting: Boolean, tier: ModelSize?) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(intrinsicSize = IntrinsicSize.Min)
            .padding(top = NotekeaDimensions.SpacingXs),
        Arrangement.End,
        Alignment.CenterVertically
    ) {
        tier?.let { ChatModelLabel(it) }

        Box(Modifier.fillMaxHeight().width(RING_SLOT_DP.dp), Alignment.Center) {
            ChatMemoryRing(
                usage,
                isCompacting,
                Modifier.offset(-NotekeaDimensions.SpacingXs)
            )
        }
    }
}

@Preview
@Composable
private fun ChatPanelPreview() {
    NotekeaPreviewThemes {
        Box(Modifier.size(PREVIEW_WIDTH_DP.dp, PREVIEW_HEIGHT_DP.dp)) {
            ChatPanel(
                ChatPreviewData.state,
                {},
                remember { FocusRequester() }
            )
        }
    }
}
