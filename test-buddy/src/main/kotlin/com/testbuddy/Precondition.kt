package com.testbuddy

public class Precondition(public val missing: String, internal val isMet: () -> Boolean)

internal fun AutomatedCase.canRun(): Boolean = precondition?.isMet?.invoke() ?: true
