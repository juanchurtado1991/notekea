package com.testbuddy.app

import com.testbuddy.CaseResult
import com.testbuddy.ManualAnswer

internal data class ManagerState(
    val tab: ManagerTab = ManagerTab.AUTOMATIC,
    val results: Map<String, CaseResult> = emptyMap(),
    val isRunning: Boolean = false,
    val runningId: String? = null,
    val runningSteps: List<String> = emptyList(),
    val startedAt: Long? = null,
    val manualIndex: Int = 0,
    val manualStep: Int = 0,
    val answers: Map<String, ManualAnswer> = emptyMap(),
    val report: String = ""
)
