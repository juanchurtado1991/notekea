package com.testbuddy.app

import java.nio.file.Files
import java.nio.file.Path

/**
 * Keeps items in [file], one line each of tab-separated fields ([LineEscape]d): [fields] writes an item, [parse] reads
 * one back (null for a line it cannot read) and [id] keys the items loaded.
 */
internal class LineStore<T>(
    private val file: Path,
    private val fields: (T) -> List<String>,
    private val parse: (List<String>) -> T?,
    private val id: (T) -> String
) {
    fun load(): Map<String, T> {
        if (!Files.isRegularFile(file)) return emptyMap()

        return Files
            .readAllLines(file)
            .mapNotNull { line -> parse(line.split(SEPARATOR).map(LineEscape::unescape)) }
            .associateBy(id)
    }

    fun save(items: Collection<T>) {
        Files.createDirectories(file.parent)
        Files.write(file, items.map { item -> fields(item).joinToString(SEPARATOR) { LineEscape.escape(it) } })
    }

    private companion object {
        const val SEPARATOR = "\t"
    }
}
