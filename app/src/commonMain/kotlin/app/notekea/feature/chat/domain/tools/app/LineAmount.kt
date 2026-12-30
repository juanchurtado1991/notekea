package app.notekea.feature.chat.domain.tools.app

import app.notekea.core.common.figures.Figure
import app.notekea.core.common.figures.FigureReader

internal object LineAmount {
    private val CURRENCY = Regex("\\p{Sc}")
    private val UNIT = Regex("\\d\\s?\\p{L}+\\d$")

    fun of(text: String): Figure? {
        val figures = FigureReader(text).allIn(text)
        return figures.firstOrNull { it.unit?.matches(CURRENCY) == true }
            ?: figures.lastOrNull { !UNIT.containsMatchIn(text.take(it.range.last + 1)) }
            ?: figures.lastOrNull()
    }
}
