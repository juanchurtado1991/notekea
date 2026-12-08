package app.notekea.chat.presentation.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaStatusRing
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.chat_goal_steps_hidden
import app.notekea.resources.chat_goal_steps_shown

private const val MARK_DP = 12

/** The line a turn's steps fold under: a button that opens and closes them, saying to a screen reader which it is. */
@Composable
internal fun TaskHeader(text: String, isDone: Boolean, isOpen: Boolean, onToggle: () -> Unit) {
    val said = if (isOpen) Res.string.chat_goal_steps_shown else Res.string.chat_goal_steps_hidden
    val state = replyString(resource = said)

    Row(
        modifier = Modifier
            .clip(shape = MaterialTheme.shapes.small)
            .pointerHoverIcon(icon = PointerIcon.Hand)
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics {
                stateDescription = state

                val toggled = {
                    onToggle()
                    true
                }

                if (isOpen) collapse(action = toggled) else expand(action = toggled)
            },
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TaskMark(isDone = isDone)

        Text(
            text = text,
            modifier = Modifier.weight(weight = 1f, fill = false),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Icon(
            imageVector = if (isOpen) NotekeaIcons.Collapse else NotekeaIcons.Expand,
            contentDescription = null,
            modifier = Modifier.size(size = MARK_DP.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** A step of the turn, ticked or turning, [times] made in a row said after it, never cut with a long name. */
@Composable
internal fun TaskLine(text: String, times: Int = 1, isDone: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    val color = if (isDone) colors.onSurfaceVariant else colors.onSurface

    Row(
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TaskMark(isDone = isDone)

        Text(
            text = text,
            modifier = Modifier.weight(weight = 1f, fill = false),
            style = MaterialTheme.typography.bodySmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (times > 1) {
            Text(text = "×$times", style = MaterialTheme.typography.bodySmall, color = color)
        }
    }
}

@Composable
private fun TaskMark(isDone: Boolean) {
    Box(
        modifier = Modifier.size(size = MARK_DP.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isDone) {
            Icon(
                imageVector = NotekeaIcons.Checked,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        } else {
            NotekeaStatusRing(fraction = null)
        }
    }
}

@Preview
@Composable
private fun TaskHeaderPreview() {
    NotekeaPreviewThemes {
        TaskHeader(
            text = "Look in your notes · Steps: 3",
            isDone = true,
            isOpen = false,
            onToggle = {}
        )
    }
}

@Preview
@Composable
private fun TaskLinePreview() {
    NotekeaPreviewThemes { TaskLine(text = "Read Atomic Habits", times = 3) }
}
