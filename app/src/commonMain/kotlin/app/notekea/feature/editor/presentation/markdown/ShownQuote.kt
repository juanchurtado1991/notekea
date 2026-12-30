package app.notekea.feature.editor.presentation.markdown

import app.notekea.core.common.markdown.CalloutHeader

data class ShownQuote(
    val start: Int,
    val end: Int,
    val header: CalloutHeader? = null,
    val iconAt: Int = start,
    val isTitled: Boolean = true
)
