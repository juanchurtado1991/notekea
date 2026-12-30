package app.notekea.feature.editor.presentation.outline

import app.notekea.core.notes.domain.text.OutlineHeading

internal class OutlineContent(
    val headings: List<OutlineHeading>,
    val current: () -> Int,
    val onHeadingClick: (Int) -> Unit,
    val onLeave: () -> Unit
)
