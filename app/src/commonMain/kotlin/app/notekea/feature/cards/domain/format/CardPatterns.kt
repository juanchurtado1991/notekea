package app.notekea.feature.cards.domain.format

import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.frontmatter.YamlValues

internal object CardPatterns {
    val WORD = Regex("[\\p{L}\\p{N}]+")

    private val ADDRESS = Regex("\\w+://\\S+")

    val NAMED_FACT = Regex("\\p{L}[\\p{L}\\d _-]{2,}:\\s+(\\S.*)")

    fun saidOf(value: String): String = ADDRESS.replace(MarkdownPatterns.LINK.replace(value, ""), "")

    fun isFlag(value: String): Boolean = YamlValues.isYesOrNo(value.trim().trimEnd('.'))
}
