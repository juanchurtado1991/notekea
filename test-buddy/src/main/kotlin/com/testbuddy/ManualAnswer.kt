package com.testbuddy

public sealed class ManualAnswer {
    public abstract val id: String

    public data class Passed(override val id: String) : ManualAnswer()

    public data class Failed(
        override val id: String,
        val note: String,
        val screenshot: String? = null,
        val steps: List<String> = emptyList()
    ) : ManualAnswer()

    public data class NotRun(override val id: String) : ManualAnswer()
}
