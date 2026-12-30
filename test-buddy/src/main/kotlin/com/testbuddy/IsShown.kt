package com.testbuddy

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.isDisplayed

/** A node that went away is not shown, where `isDisplayed` would fail the case. */
public fun SemanticsNodeInteraction.isShown(): Boolean = runCatching {
    isDisplayed()
}.getOrDefault(false)
