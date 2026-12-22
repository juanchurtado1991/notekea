package com.testbuddy.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.testbuddy.Suite
import java.nio.file.Path

/**
 * The manager window's content: the app, its version and the machine at the top, the Automatic, Manual and Report
 * tabs, and the tab's screen.
 */
@Composable
internal fun ManagerContent(
    suite: Suite,
    machine: String,
    dataFolder: Path,
    state: ManagerState,
    actions: ManagerActions
) {
    Column(Modifier.fillMaxSize().background(Color.White)) {
        TitleBar("${suite.appName} QA", "${suite.version} · $machine")

        Tabs(state.tab, actions.onTab)

        Box(
            Modifier.fillMaxSize().padding(14.dp, end = 14.dp, bottom = 12.dp)
        ) {
            when (state.tab) {
                ManagerTab.AUTOMATIC -> {
                    AutomaticTab(suite.automated, state, actions)
                }

                ManagerTab.MANUAL -> {
                    ManualTab(
                        suite.appName,
                        openDataHint = suite.openDataHint,
                        cases = suite.manual,
                        dataFolder = dataFolder,
                        state = state,
                        actions = actions
                    )
                }

                ManagerTab.REPORT -> {
                    ReportTab(state, actions)
                }
            }
        }
    }
}

@Composable
private fun TitleBar(title: String, subtitle: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(color = AutoTestColors.Page)
            .padding(14.dp, 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(size = 22.dp).background(
                AutoTestColors.Running,
                RoundedCornerShape(6.dp)
            ),
            Alignment.Center
        ) { Text("TB", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold) }

        Column(Modifier.padding(start = 8.dp)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, fontSize = 10.sp, color = AutoTestColors.Muted, maxLines = 1)
        }
    }
}

@Composable
private fun Tabs(selected: ManagerTab, onSelect: (ManagerTab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .background(color = AutoTestColors.Quiet, shape = RoundedCornerShape(8.dp))
            .padding(3.dp)
    ) {
        ManagerTab.entries.forEach { tab ->
            val isSelected = tab == selected

            Box(
                Modifier
                    .weight(weight = 1f)
                    .background(
                        color = if (isSelected) Color.White else Color.Transparent,
                        shape = RoundedCornerShape(6.dp)
                    ).clickable { onSelect(tab) }
                    .padding(vertical = 6.dp),
                Alignment.Center
            ) {
                Text(
                    tab.label(LocalTesterTexts.current),
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}
