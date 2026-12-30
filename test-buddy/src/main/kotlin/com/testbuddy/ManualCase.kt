package com.testbuddy

public class ManualCase internal constructor(
    public val id: String,
    public val reason: ManualReason,
    public val data: List<String>,
    public val title: String,
    public val steps: String,
    public val expected: String,
    public val passLabel: String,
    public val failLabel: String,
    public val launchEnvironment: Map<String, String>
) {
    /** Lines starting with a number (`2. Click About.`) begin a step; other lines belong to the step before. */
    public val stepList: List<String> = steps
        .lines()
        .fold(initial = emptyList<String>()) { list, line ->
            val numbered = STEP_NUMBER.find(line)

            when {
                numbered != null -> list + line.removeRange(numbered.range).trim()
                list.isEmpty() -> listOf(line.trim())
                else -> list.dropLast(n = 1) + (list.last() + " " + line.trim()).trim()
            }
        }.filter { it.isNotBlank() }

    private companion object {
        val STEP_NUMBER = Regex("^\\s*\\d+\\.\\s+")
    }
}
