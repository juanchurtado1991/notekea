package com.testbuddy

import com.testbuddy.app.TesterTexts

@TestBuddyDsl
public class ManualCaseBuilder internal constructor(
    private val id: String,
    private val reason: ManualReason,
    language: TesterLanguage
) {
    private val data = mutableListOf<String>()
    private var title: String? = null
    private var steps: String? = null
    private var expected: String? = null
    private var passLabel = TesterTexts.of(language).passed
    private var failLabel = TesterTexts.of(language).failed
    private val launchEnvironment = mutableMapOf<String, String>()

    public fun prepare(vararg folders: String) {
        data.addAll(folders)
    }

    public fun title(text: String) {
        title = text
    }

    public fun steps(text: String) {
        steps = text
    }

    public fun expected(text: String) {
        expected = text
    }

    public fun answers(passed: String, failed: String) {
        passLabel = passed
        failLabel = failed
    }

    public fun launchWith(name: String, value: String) {
        launchEnvironment[name] = value
    }

    internal fun build(): ManualCase = ManualCase(
        id,
        reason,
        data.toList(),
        requireNotNull(title) { "Manual case $id has no title" },
        requireNotNull(steps) { "Manual case $id has no steps" },
        requireNotNull(expected) { "Manual case $id has no expected result" },
        passLabel,
        failLabel,
        launchEnvironment.toMap()
    )
}
