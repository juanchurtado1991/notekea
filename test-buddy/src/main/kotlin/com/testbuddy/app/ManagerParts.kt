package com.testbuddy.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.testbuddy.AutomatedCase
import com.testbuddy.CaseResult
import com.testbuddy.canRun

/**
 * A tab's screen: its [body], which scrolls when the window is too short for it, and its [actions] under it, always
 * on screen (at 200% on macOS and on Windows the window is shorter than a case).
 */
@Composable
internal fun TabLayout(
    actions: @Composable ColumnScope.() -> Unit,
    body: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier.fillMaxSize(),
        Arrangement.spacedBy(10.dp)
    ) {
        Column(
            Modifier
                .weight(weight = 1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            Arrangement.spacedBy(10.dp),
            content = body
        )

        actions()
    }
}

/** A small rounded count in a color: `✓ 31 passed`. */
@Composable
internal fun CountChip(text: String, color: Color) {
    Text(
        text,
        fontSize = 11.sp,
        color = color,
        modifier = Modifier
            .background(
                color = color.copy(0.1f),
                shape = RoundedCornerShape(10.dp)
            ).padding(8.dp, 3.dp)
    )
}

/** Under the counts, what this machine lacks for the cases it skipped: "3 skipped: they need a chat model…". */
@Composable
internal fun UnmetNote(cases: List<AutomatedCase>, results: Collection<CaseResult>) {
    val skipped = results.filterIsInstance<CaseResult.Skipped>().map { it.id }.toSet()

    cases
        .filter {
            it.id in skipped && !it.canRun()
        }.groupBy { it.precondition?.missing }
        .forEach { (missing, needy) ->
            Text(
                LocalTesterTexts.current.skippedNeed(needy.size, missing.orEmpty()),
                fontSize = 12.sp,
                color = AutoTestColors.Muted
            )
        }
}

/** A section's small capital title: NOW, RECENT. */
@Composable
internal fun SectionLabel(text: String) {
    Text(
        text,
        fontSize = 10.sp,
        color = AutoTestColors.Muted,
        fontWeight = FontWeight.SemiBold
    )
}

/**
 * Steps as a line: the [done] ones with ✓, the [current] one in bold with …, the [pending] ones grey; how both the
 * running automatic case and the manual case show where they are.
 */
@Composable
internal fun StepTimeline(
    done: List<String>,
    current: String?,
    pending: List<String> = emptyList()
) {
    done.forEach { StepRow(it, CaseStatus.PASSED) }
    current?.let { StepRow(it, CaseStatus.RUNNING) }
    pending.forEach { StepRow(it, CaseStatus.WAITING) }
}

@Composable
private fun StepRow(text: String, status: CaseStatus) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        StatusBadge(status)

        val isRunning = status == CaseStatus.RUNNING

        Text(
            text,
            fontSize = 12.sp,
            fontWeight = if (isRunning) FontWeight.SemiBold else FontWeight.Normal,
            color = if (status == CaseStatus.WAITING) AutoTestColors.Muted else Color.Unspecified
        )
    }
}
