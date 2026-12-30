package app.notekea.core.presentation

import androidx.compose.runtime.Composable
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalMoment
import app.notekea.core.domain.time.twoDigits
import app.notekea.resources.Res
import app.notekea.resources.date_long
import app.notekea.resources.date_short
import app.notekea.resources.date_with_time
import app.notekea.resources.months_short
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/*
 * Dates as people read them, in the interface's language (5.2): "Nov 11, 2026" or "11 nov 2026". File names and
 * Obsidian's formats keep MomentFormat, whose names are English or the vault's own.
 */

/** Without the year when [withYear] is false. */
@Composable
fun readableDate(date: CalendarDate, withYear: Boolean = true): String {
    val month = stringArrayResource(resource = Res.array.months_short)[date.month - 1]

    return if (withYear) {
        stringResource(Res.string.date_long, date.day, month, date.year)
    } else {
        stringResource(Res.string.date_short, date.day, month)
    }
}

/** 24-hour clock: "Nov 11, 2026, 15:58". */
@Composable
fun readableMoment(moment: LocalMoment): String = stringResource(
    Res.string.date_with_time,
    readableDate(moment.date),
    "${moment.hour.twoDigits()}:${moment.minute.twoDigits()}"
)
