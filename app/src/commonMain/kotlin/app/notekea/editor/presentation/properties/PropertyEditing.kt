package app.notekea.editor.presentation.properties

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.FrontmatterPatch
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.editor.presentation.model.PropertyIntent

/**
 * The note's frontmatter after an edit of its properties ([PropertyIntent]): one property patched, added, renamed or
 * removed, or the source view's YAML put back between the `---` lines. Null when the edit is not one to make (an
 * invalid or taken name, a property that is not there), so nothing is written.
 */
internal class PropertyEditing {
    private val patch = FrontmatterPatch()

    fun headerAfter(
        intent: PropertyIntent,
        header: String,
        content: FrontmatterContent,
        today: CalendarDate,
        startStatus: String,
        lineBreak: String
    ): String? {
        val keys = (content as? FrontmatterContent.Properties)?.properties.orEmpty().map { it.key }

        return when (intent) {
            is PropertyIntent.OnValueChange -> {
                patch.set(header, intent.key, intent.value)
            }

            is PropertyIntent.OnAddCustom -> {
                val key = intent.property.name

                if (keys.has(key)) {
                    null
                } else {
                    patch.add(
                        header,
                        key,
                        intent.property.type.emptyValue(today),
                        lineBreak
                    )
                }
            }

            is PropertyIntent.OnAddKnown -> {
                val key = intent.property.key
                val value = intent.property.startValue(today, startStatus)
                if (keys.has(key)) null else patch.add(header, key, value, lineBreak)
            }

            is PropertyIntent.OnStatusAdd -> {
                patch.set(
                    header,
                    intent.key,
                    PropertyValue.Text(intent.status)
                )
            }

            is PropertyIntent.OnRemove -> {
                patch.remove(header, intent.key)
            }

            is PropertyIntent.OnRename -> {
                renamed(intent, header, keys)
            }

            is PropertyIntent.OnSourceCommit -> {
                sourceHeader(intent.yaml, header, lineBreak)
            }

            is PropertyIntent.OnSourceEdit -> {
                sourceHeader(intent.yaml, header, lineBreak)
            }

            PropertyIntent.OnSourceToggle,
            PropertyIntent.OnCustomSettings -> {
                null
            }
        }
    }

    private fun renamed(
        intent: PropertyIntent.OnRename,
        header: String,
        keys: List<String>
    ): String? {
        val isValid = PropertyKeys.isValid(intent.to, keys, intent.from)
        if (!isValid) return null
        return patch.rename(header, intent.from, intent.to)
    }

    /** The frontmatter holding [yaml] as typed, its line breaks the note's; none when the source was emptied. */
    private fun sourceHeader(yaml: String, header: String, lineBreak: String): String {
        if (yaml.isBlank()) {
            return FrontmatterBlocks.of(header)?.prefix
                ?: StringPatterns.EMPTY
        }

        val lines = listOf(FrontmatterBlocks.DELIMITER) + yaml.trimEnd().lines() +
            FrontmatterBlocks.DELIMITER

        val prefix = FrontmatterBlocks.of(header)?.prefix ?: StringPatterns.EMPTY

        return prefix + lines.joinToString(lineBreak) + lineBreak
    }

    // A key the note has in any case (`Status` from Obsidian): adding `status` beside it would write the key twice.
    private fun List<String>.has(key: String): Boolean = any {
        it.equals(key, true)
    }

    companion object {
        /**
         * The YAML of [header], the lines between its `---`, as the source view shows it; empty without frontmatter.
         */
        fun sourceOf(header: String): String = FrontmatterBlocks
            .of(header)
            ?.blocks
            ?.flatMap { it.lines }
            ?.joinToString(separator = StringPatterns.NEW_LINE)
            .orEmpty()
    }
}
