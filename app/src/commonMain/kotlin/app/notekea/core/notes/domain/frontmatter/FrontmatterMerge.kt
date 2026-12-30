package app.notekea.core.notes.domain.frontmatter

class FrontmatterMerge {
    private val reader = FrontmatterReader()

    fun merge(noteHeader: String, templateHeader: String): String {
        val template = FrontmatterBlocks.of(templateHeader) ?: return noteHeader

        val note = FrontmatterBlocks.of(noteHeader)
            ?: return FrontmatterBlocks.markOf(header = noteHeader) +
                templateHeader.removePrefix(FrontmatterBlocks.BYTE_ORDER_MARK)

        val blocks = note.blocks.toMutableList()

        template
            .blocks
            .withIndex()
            .forEach { (position, added) ->
                val key = added.key ?: return@forEach
                val index = blocks.indexOfFirst { it.isNamed(key) }

                when {
                    index < 0 -> {
                        val notes = notesAfter(template, position)
                        blocks += listOfNotNull(added, notes)
                    }

                    key.lowercase() in YamlValues.LIST_KEYS -> {
                        blocks[index] = withItems(blocks[index], added)
                    }
                }
            }

        return note.copy(blocks, endsWithLineBreak = true).toHeader()
    }

    private fun withItems(block: FrontmatterBlocks.Block, added: FrontmatterBlocks.Block): FrontmatterBlocks.Block {
        val items = itemsOf(block) ?: return block

        val missing = itemsOf(block = added).orEmpty().filterNot {
            it in items
        }

        if (missing.isEmpty()) return block
        val written = YamlValues.writtenItems(block)

        val lines = (items + missing).map {
            it to ITEM_PREFIX + (written[it] ?: YamlValues.written(it))
        }

        val key = block.lines.first().substringBefore(FrontmatterBlocks.KEY_SEPARATOR)

        return block.copy(listOf(key + FrontmatterBlocks.KEY_SEPARATOR + block.keyComment) + block.withNotes(lines))
    }

    private fun notesAfter(template: FrontmatterBlocks, position: Int): FrontmatterBlocks.Block? = template
        .blocks
        .getOrNull(position + 1)
        ?.takeIf { it.key == null }

    private fun itemsOf(block: FrontmatterBlocks.Block): List<String>? = (
        reader.valueOf(block = block) as? PropertyValue.Items
    )?.items?.distinct()

    companion object {
        private const val ITEM_PREFIX = "  - "
    }
}
