package app.notekea.chat.presentation.view

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.NewNotePlace
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatAction
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.chat.presentation.viewmodel.nameOf
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.fields.NotekeaCheckbox
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.designsystem.theme.motionTween
import app.notekea.resources.Res
import app.notekea.resources.chat_action_cancel
import app.notekea.resources.chat_action_cancelled
import app.notekea.resources.chat_action_cards_count
import app.notekea.resources.chat_action_confirm
import app.notekea.resources.chat_action_confirm_some
import app.notekea.resources.chat_action_done_title
import app.notekea.resources.chat_action_dropped
import app.notekea.resources.chat_action_replaced
import app.notekea.resources.chat_action_running
import app.notekea.resources.chat_action_template
import app.notekea.resources.chat_action_today
import app.notekea.resources.chat_action_trash
import app.notekea.resources.chat_action_trash_note
import app.notekea.resources.chat_action_undo
import app.notekea.resources.chat_action_undone
import app.notekea.resources.chat_action_will
import org.jetbrains.compose.resources.StringResource

private const val ARROW = " → "

// The figures a rewrite left out, the first ones: a long list would push the card's buttons out of sight.
private const val DROPPED_SHOWN = 12

// A change left out of Do it stays on the card, faded.
private const val LEFT_OUT_ALPHA = 0.45f

/**
 * The card of an action turn (3.9): what Notekea will do, one line per step with every note it touches and the start
 * of the text it will write, with Do it and Cancel; once done, the same lines under "Done:" with Undo.
 */
@Composable
internal fun ChatActionCard(
    action: ChatAction,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onUndo: () -> Unit,
    onPlace: (step: Int, folder: RelativePath) -> Unit = { _, _ -> },
    onToggle: (step: Int) -> Unit = {}
) {
    val fade = motionTween<Float>(durationMillis = NotekeaDimensions.MOTION_SHORT_MILLIS)

    val title = when (action.status) {
        ActionStatus.DONE, ActionStatus.UNDONE -> Res.string.chat_action_done_title
        else -> Res.string.chat_action_will
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = NotekeaDimensions.BorderWidth,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.medium
            )
            .padding(all = NotekeaDimensions.SpacingM),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
    ) {
        Text(
            text = replyString(resource = title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val isProposed = action.status == ActionStatus.PROPOSED

        // Each of several changes can be left out before Do it (design C, the developer's pick, 2026-12-14).
        val isChoosing = isProposed && action.steps.size > 1

        action.steps.forEachIndexed { index, step ->
            val isChecked = index !in action.left

            StepLine(
                step = step,
                onPlace = { folder: RelativePath -> onPlace(index, folder) }.takeIf {
                    isProposed &&
                        isChecked &&
                        NewNotePlace.isChosenFor(step = step)
                },
                checked = isChecked.takeIf { isChoosing },
                onToggle = { onToggle(index) }
            )
        }

        val isTrashing = action.steps.any { it.kind == ActionKind.TRASH }

        if (isTrashing) Quiet(resource = Res.string.chat_action_trash_note)

        AnimatedContent(
            targetState = action.status,
            transitionSpec = {
                fadeIn(animationSpec = fade).togetherWith(fadeOut(animationSpec = fade))
            }
        ) { status ->
            CardFooter(
                status = status,
                chosen = action.chosen.size to action.steps.size,
                onConfirm = onConfirm,
                onCancel = onCancel,
                onUndo = onUndo
            )
        }
    }
}

@Composable
private fun CardFooter(
    status: ActionStatus,
    chosen: Pair<Int, Int>,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onUndo: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(
            space = NotekeaDimensions.SpacingS,
            alignment = Alignment.End
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (status) {
            ActionStatus.PROPOSED -> {
                NotekeaButton(
                    text = replyString(resource = Res.string.chat_action_cancel),
                    onClick = onCancel,
                    style = NotekeaButtonStyle.SECONDARY
                )

                val (checked, all) = chosen

                val confirm = if (checked == all) {
                    replyString(resource = Res.string.chat_action_confirm)
                } else {
                    replyString(Res.string.chat_action_confirm_some, checked, all)
                }

                NotekeaButton(
                    text = confirm,
                    onClick = onConfirm,
                    enabled = checked > 0
                )
            }

            ActionStatus.RUNNING -> {
                Quiet(resource = Res.string.chat_action_running)
            }

            ActionStatus.DONE -> {
                NotekeaButton(
                    text = replyString(resource = Res.string.chat_action_undo),
                    onClick = onUndo,
                    style = NotekeaButtonStyle.TEXT
                )
            }

            ActionStatus.UNDONE -> {
                Quiet(resource = Res.string.chat_action_undone)
            }

            ActionStatus.CANCELLED -> {
                Quiet(resource = Res.string.chat_action_cancelled)
            }

            ActionStatus.REPLACED -> {
                Quiet(resource = Res.string.chat_action_replaced)
            }

            else -> {}
        }
    }
}

/**
 * One step: its icon and verb, what it acts on, and the start of what it writes; with [checked], a box that leaves
 * it out of Do it ([onToggle]), shown faded and struck through while unchecked.
 */
@Composable
private fun StepLine(
    step: ActionStep,
    onPlace: ((RelativePath) -> Unit)?,
    checked: Boolean? = null,
    onToggle: () -> Unit = {}
) {
    val isLeftOut = checked == false
    val decoration = if (isLeftOut) TextDecoration.LineThrough else null

    Column(
        modifier = Modifier.alpha(alpha = if (isLeftOut) LEFT_OUT_ALPHA else 1f),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
            verticalAlignment = Alignment.Top
        ) {
            if (checked != null) {
                NotekeaCheckbox(
                    checked = checked,
                    onClick = onToggle,
                    label = replyString(resource = verbOf(step = step))
                )
            }

            Icon(
                imageVector = iconOf(kind = step.kind),
                contentDescription = null,
                modifier = Modifier.size(size = NotekeaDimensions.IconSize),
                tint = MaterialTheme.colorScheme.primary
            )

            Column {
                Text(
                    text = replyString(resource = verbOf(step = step)),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = decoration
                )

                val target = targetOf(step = step)

                if (target.isNotEmpty()) {
                    Text(
                        text = target,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textDecoration = decoration
                    )
                }
            }
        }

        if (step.kind in LINE_CHANGES) ChatLineChange(step = step)

        if (onPlace != null) {
            ChatNotePlace(
                folder = NewNotePlace.of(step = step),
                folders = LocalVaultFolders.current,
                onChoose = onPlace
            )
        }

        step.content.forEach {
            DraftPreview(
                draft = it,
                shown = shownOf(step = step, draft = it)
            )
        }

        // What a note written again no longer holds, said before Do it: nothing leaves it unseen.
        if (step.dropped.isNotEmpty()) {
            Text(
                text = replyString(
                    Res.string.chat_action_dropped,
                    step.dropped.joinToString(limit = DROPPED_SHOWN)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/** What a step acts on, as the person names it: notes by name, pages read by address, folders by path. */
@Composable
private fun targetOf(step: ActionStep): String {
    val sources = step.notes.map { it.nameWithoutExtension } + step.pages.map { it.address }
    val notes = sources.joinToString()
    val today = replyString(resource = Res.string.chat_action_today)
    val folder = step.folder?.value

    return when (step.kind) {
        ActionKind.CREATE_CHART ->
            step.content.firstOrNull()?.path?.let { nameOf(path = it) } ?: step.title.orEmpty()

        ActionKind.CREATE_NOTE -> listOfNotNull(
            step
                .content
                .firstOrNull()
                ?.path
                ?.let { nameOf(path = it) } ?: listOfNotNull(folder, step.title).joinToString("/"),
            step.template?.let {
                replyString(Res.string.chat_action_template, it.nameWithoutExtension)
            }
        ).joinToString(separator = "\n")

        ActionKind.WRITE_FROM_NOTES -> step.content.joinToString {
            nameOf(path = it.path)
        } + "\n← " + notes

        ActionKind.NOTES_FROM_TEXT ->
            step.folder?.value.orEmpty()

        ActionKind.MAKE_CARDS ->
            notes + "\n" + step
                .text
                .orEmpty()
                .lines()
                .count {
                    "::" in it
                }
                .let { replyString(Res.string.chat_action_cards_count, it) }

        ActionKind.CLIP_URL -> step.content.joinToString {
            nameOf(path = it.path)
        } + "\n← " + step.url.orEmpty()

        ActionKind.APPEND_TEXT, ActionKind.ADD_TASK ->
            notes.ifEmpty { today } + "\n" + step.text.orEmpty()

        ActionKind.SET_PROPERTY -> "${step.property}: ${step.value}\n$notes"

        ActionKind.ADD_TAG -> "#${step.tag}\n$notes"

        ActionKind.COMPLETE_TASK -> "$notes\n${step.text}"

        // The note and both lines show in the box under it.
        ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE -> ""

        ActionKind.LINK_NOTES ->
            notes + ARROW + step.target?.nameWithoutExtension.orEmpty()

        ActionKind.RENAME -> (folder ?: notes) + ARROW + step.title.orEmpty()

        ActionKind.MOVE -> (folder ?: notes) + ARROW + step.target?.value.orEmpty()

        else -> listOfNotNull(folder, notes.ifEmpty { null }, step.panel, step.theme, step.text)
            .joinToString(separator = "\n")
    }
}

private fun nameOf(path: RelativePath): String = path.bare()

private fun iconOf(kind: ActionKind): ImageVector = when (kind) {
    ActionKind.CREATE_NOTE,
    ActionKind.WRITE_FROM_NOTES,
    ActionKind.NOTES_FROM_TEXT,
    ActionKind.CLIP_URL,
    ActionKind.MAKE_CARDS ->
        NotekeaIcons.NewNote

    ActionKind.APPEND_TEXT -> NotekeaIcons.Note

    ActionKind.CREATE_CHART -> NotekeaIcons.Chart

    ActionKind.SET_PROPERTY -> NotekeaIcons.Properties

    ActionKind.ADD_TAG -> NotekeaIcons.Tag

    ActionKind.ADD_TASK, ActionKind.COMPLETE_TASK -> NotekeaIcons.Checklist

    ActionKind.LINK_NOTES -> NotekeaIcons.NoteLink

    ActionKind.BOOKMARK -> NotekeaIcons.Bookmark

    ActionKind.CREATE_FOLDER -> NotekeaIcons.NewFolder

    ActionKind.REMOVE_LINE -> NotekeaIcons.Delete

    ActionKind.RENAME, ActionKind.CHANGE_LINE, ActionKind.REWRITE_NOTE -> NotekeaIcons.Rename

    ActionKind.MOVE -> NotekeaIcons.FolderOpen

    ActionKind.TRASH -> NotekeaIcons.Delete

    ActionKind.REMEMBER -> NotekeaIcons.Bookmark

    ActionKind.FORGET -> NotekeaIcons.Delete

    ActionKind.OPEN_NOTE, ActionKind.OPEN_TODAY -> NotekeaIcons.Note

    ActionKind.SEARCH -> NotekeaIcons.SearchNotes

    ActionKind.TOGGLE_SOURCE -> NotekeaIcons.Source

    ActionKind.SET_THEME -> NotekeaIcons.ModeLight

    else -> NotekeaIcons.SidePanel
}

@Composable
private fun Quiet(resource: StringResource) {
    Text(
        text = replyString(resource = resource),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Preview
@Composable
private fun ChatActionCardPreview() {
    NotekeaPreviewThemes {
        ChatActionCard(
            action = ChatPreviewData.proposed,
            onConfirm = {},
            onCancel = {},
            onUndo = {}
        )
    }
}
