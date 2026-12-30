package app.notekea.feature.editor.presentation.view

import androidx.compose.ui.text.TextRange
import app.notekea.feature.editor.domain.blocks.NoteBlocks

internal data class BlockItems(val blocks: NoteBlocks, val window: IntRange) {
    private val span: Int get() = window.last - window.first

    val count: Int get() = blocks.size - span

    val shown: TextRange
        get() = TextRange(blocks.start(window.first), blocks.textEnd(window))

    fun isWindow(item: Int): Boolean = item == window.first

    fun blockOf(item: Int): Int = if (item <= window.first) item else item + span

    fun itemOf(block: Int): Int = when {
        block < window.first -> block
        block <= window.last -> window.first
        else -> block - span
    }

    fun textOf(text: CharSequence, block: Int): String = text.substring(
        blocks.start(block),
        blocks.textEnd(block..block)
    )
}
