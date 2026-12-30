package app.notekea.editor.presentation.markdown

import app.notekea.core.domain.markdown.CalloutHeader

data class ShownQuote(
    val start: Int,
    val end: Int,
    val header: CalloutHeader? = null,
    val iconAt: Int = start,
    val isTitled: Boolean = true
)
