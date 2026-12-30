package com.testbuddy.app

import com.testbuddy.ManualCaseBuilder

internal fun ManualCaseBuilder.texts(title: String) {
    title(title)
    steps("Do it")
    expected("It works")
}
