package app.notekea.core.notes.domain.frontmatter

/**
 * Merges a template's frontmatter as Obsidian does: missing properties are added, existing ones keep their value, list
 * properties gain missing items. Other lines stay byte for byte.
 */
class FrontmatterMerge {
    private val reader = FrontmatterReader()

    fun merge(noteHeader: String, templateHeader: String): String {
        val template = FrontmatterBlocks.of(templateHeader) ?: return noteHeader

        // A note with a byte order mark and no frontmatter keeps its mark before the template's frontmatter.
        val note = FrontmatterBlocks.of(noteHeader)
            ?: return FrontmatterBlocks.markOf(header = noteHeader) +
                templateHeader.removePrefix(FrontmatterBlocks.BYTE_ORDER_MARK)

        val blocks = note.blocks.toMutableList()

        template
            .blocks
            .withIndex()
            .filter { it.value.key != null }
            .forEach { (position, added) ->
                val index = blocks.indexOfFirst { it.key == added.key }

                when {
                    // The comment and blank lines under a property come with it.
                    index < 0 -> {
                        val notes = notesAfter(template, position)
                        blocks += listOfNotNull(added, notes)
                    }

                    added.key?.lowercase() in LIST_KEYS -> {
                        blocks[index] = withItems(
                            blocks[index],
                            added
                        )
                    }
                }
            }

        return note.copy(blocks, endsWithLineBreak = true).toHeader()
    }

    /** [block] as a block list with the items of [added] it lacks; unchanged when it lacks none. */
    private fun withItems(
        block: FrontmatterBlocks.Block,
        added: FrontmatterBlocks.Block
    ): FrontmatterBlocks.Block {
        val items = itemsOf(block) ?: return block

        val missing = itemsOf(block = added).orEmpty().filterNot {
            it in items
        }

        if (missing.isEmpty()) return block
        val written = YamlValues.writtenItems(block)

        val kept = items.map {
            written[it] ?: YamlValues.written(it)
        }

        val key = block.lines.first().substringBefore(FrontmatterBlocks.KEY_SEPARATOR)

        val lines = listOf(key + FrontmatterBlocks.KEY_SEPARATOR) +
            (
                kept + missing.map { YamlValues.written(it) }
            ).map {
                ITEM_PREFIX + it
            }

        return block.copy(lines)
    }

    /** The comment and blank lines after the property at [position] of [template], or null. */
    private fun notesAfter(
        template: FrontmatterBlocks,
        position: Int
    ): FrontmatterBlocks.Block? = template
        .blocks
        .getOrNull(position + 1)
        ?.takeIf { it.key == null }

    /** Each once; null when [block] holds anything else, which only the source can edit. */
    private fun itemsOf(block: FrontmatterBlocks.Block): List<String>? = (
        reader.valueOf(block = block) as? PropertyValue.Items
    )?.items?.distinct()

    companion object {
        private const val ITEM_PREFIX = "  - "
        private val LIST_KEYS = setOf("tags", "aliases", "cssclasses")
    }
}
