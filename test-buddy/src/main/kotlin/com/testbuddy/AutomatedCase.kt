package com.testbuddy

import kotlin.time.Duration

public class AutomatedCase internal constructor(
    public val id: String,
    public val title: String,
    public val timeout: Duration,
    public val precondition: Precondition?,
    internal val window: WindowSize?,
    internal val body: CaseScope.() -> Unit
)
