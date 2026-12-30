package com.testbuddy.app

internal enum class ManagerTab {
    AUTOMATIC,
    MANUAL,
    REPORT;

    fun label(texts: TesterTexts): String = when (this) {
        AUTOMATIC -> texts.tabAutomatic
        MANUAL -> texts.tabManual
        REPORT -> texts.tabReport
    }
}
