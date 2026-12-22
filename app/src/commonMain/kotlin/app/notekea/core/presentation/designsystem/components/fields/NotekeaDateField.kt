package app.notekea.core.presentation.designsystem.components.fields

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPopupCard
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

private const val FIELD_WIDTH_DP = 132
private const val PREVIEW_CALENDAR = "Choose a date"
private const val PREVIEW_DISPLAY = "Oct 27, 2026"
private const val PREVIEW_WIDTH_DP = 260
private val PREVIEW_DATE = CalendarDate(2026, 10, 27)

/**
 * A date edited as text ([onTextCommit] parses it) and shown as [displayText] while unfocused, with a calendar button
 * that picks a day.
 */
@Composable
fun NotekeaDateField(
    date: CalendarDate,
    text: String,
    onTextCommit: (String) -> Unit,
    onDatePick: (CalendarDate) -> Unit,
    calendarLabel: String,
    modifier: Modifier = Modifier,
    displayText: String? = null,
    today: CalendarDate? = null,
    isValid: (String) -> Boolean = { true }
) {
    var isOpen by remember { mutableStateOf(false) }

    Box(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(FIELD_WIDTH_DP.dp)) {
                NotekeaPropertyField(
                    text,
                    onTextCommit,
                    displayValue = displayText,
                    isValid = isValid
                )
            }

            NotekeaIconButton(
                NotekeaIcons.Calendar,
                calendarLabel,
                { isOpen = !isOpen },
                takesFocus = false
            )
        }

        fun pick(picked: CalendarDate) {
            isOpen = false
            onDatePick(picked)
        }

        if (isOpen) {
            NotekeaPopupCard({ isOpen = false }) {
                NotekeaCalendar(date, { pick(it) }, today)
            }
        }
    }
}

@Preview
@Composable
private fun NotekeaDateFieldPreview() {
    NotekeaPreviewThemes {
        Box(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            NotekeaDateField(
                PREVIEW_DATE,
                PREVIEW_DATE.toString(),
                {},
                {},
                PREVIEW_CALENDAR,
                displayText = PREVIEW_DISPLAY
            )
        }
    }
}
