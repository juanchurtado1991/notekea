package app.notekea.editor.presentation.outline

import app.notekea.core.notes.domain.OutlineHeading

/** What an outline shows and does: its headings, the [current] one, a heading chosen and Esc ([onLeave]). */
internal class OutlineContent(
    val headings: List<OutlineHeading>,
    val current: () -> Int,
    val onHeadingClick: (Int) -> Unit,
    val onLeave: () -> Unit
)
