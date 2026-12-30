package com.testbuddy

import androidx.compose.runtime.Composable
import java.nio.file.Path
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

@TestBuddyDsl
public class SuiteBuilder internal constructor(
    private val appName: String,
    private val version: String,
    private val language: TesterLanguage
) {
    private val automated = mutableListOf<AutomatedCase>()
    private val manual = mutableListOf<ManualCase>()
    private val dataSources = mutableListOf<Path>()
    private var window = WindowSize(DEFAULT_WIDTH, DEFAULT_HEIGHT)
    private var diagnostics: () -> String? = { null }
    private var openDataHint: String? = null
    private var content: (@Composable (CaseFolders) -> Unit)? = null

    /** The app's data folder must be [CaseFolders.appData], never the real one. */
    public fun launch(content: @Composable (folders: CaseFolders) -> Unit) {
        this.content = content
    }

    public fun data(from: Path) {
        dataSources.add(from)
    }

    public fun window(width: Int, height: Int) {
        window = WindowSize(width, height)
    }

    public fun diagnostics(read: () -> String?) {
        diagnostics = read
    }

    public fun openDataHint(text: String) {
        openDataHint = text
    }

    public fun automated(
        id: String,
        title: String,
        timeout: Duration = DEFAULT_TIMEOUT,
        window: WindowSize? = null,
        precondition: Precondition? = null,
        body: CaseScope.() -> Unit
    ) {
        automated.add(
            AutomatedCase(
                checkedId(id),
                title,
                timeout,
                window = window,
                precondition = precondition,
                body = body
            )
        )
    }

    public fun manual(id: String, reason: ManualReason, build: ManualCaseBuilder.() -> Unit) {
        manual.add(
            ManualCaseBuilder(
                id = checkedId(id),
                reason = reason,
                language = language
            ).apply(build).build()
        )
    }

    internal fun build(): Suite = Suite(
        appName,
        version,
        language,
        automated.toList(),
        manual.toList(),
        window,
        dataSources.toList(),
        diagnostics,
        openDataHint = openDataHint,
        content = requireNotNull(content) { "The suite of $appName does not say how to launch it" }
    )

    private fun checkedId(id: String): String {
        require(id.isNotBlank() && id.none(Char::isWhitespace)) {
            "A case ID has no spaces: \"$id\""
        }

        val isTaken = automated.any { it.id == id } || manual.any { it.id == id }
        require(!isTaken) { "Two cases use the ID $id" }

        return id
    }

    private companion object {
        const val DEFAULT_WIDTH = 1280
        const val DEFAULT_HEIGHT = 800
        val DEFAULT_TIMEOUT = 2.minutes
    }
}
