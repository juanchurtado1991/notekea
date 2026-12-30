package com.testbuddy.crash

import java.nio.file.Path

public data class CrashConfig(
    val appName: String,
    val version: String,
    val reportFolder: Path,
    val issueFormUrl: String? = null,
    val texts: CrashTexts = CrashTexts.english(appName),
    val isCloseLast: Boolean = true
)
