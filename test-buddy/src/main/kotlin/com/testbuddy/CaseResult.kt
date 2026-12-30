package com.testbuddy

import java.nio.file.Path
import kotlin.time.Duration

public sealed class CaseResult {
    public abstract val id: String

    public data class Passed(override val id: String, val duration: Duration) : CaseResult()

    public data class Failed(
        override val id: String,
        val message: String,
        val duration: Duration,
        val screenshot: Path? = null,
        val steps: List<String> = emptyList(),
        val cause: Throwable? = null
    ) : CaseResult()

    public data class Skipped(override val id: String) : CaseResult()
}
