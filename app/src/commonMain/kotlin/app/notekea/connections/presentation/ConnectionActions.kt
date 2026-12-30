package app.notekea.connections.presentation

import app.notekea.core.notes.domain.RelativePath

class ConnectionActions(
    val onOpen: (RelativePath) -> Unit,
    val onReveal: (RelativePath, IntRange) -> Unit,
    val onOpenBeside: (RelativePath) -> Unit,
    val onInsertLink: (RelativePath) -> Unit,
    val onShow: (RelativePath, IntRange) -> Unit = onReveal
)
