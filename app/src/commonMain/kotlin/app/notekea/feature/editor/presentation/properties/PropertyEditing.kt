package app.notekea.feature.editor.presentation.properties

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.FrontmatterPatch
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.feature.editor.presentation.model.PropertyIntent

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

            is PropertyIntent.OnSourceEdit -> {
                sourceHeader(intent.yaml, header, lineBreak)
            }

            is PropertyIntent.OnFormEdit,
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

    // Added beside `Status` for `status`, a key would be written twice and never read.
    private fun List<String>.has(key: String): Boolean = any { PropertyKeys.isSame(it, key) }

    companion object {
        fun sourceOf(header: String): String = FrontmatterBlocks
            .of(header)
            ?.blocks
            ?.flatMap { it.lines }
            ?.joinToString(separator = StringPatterns.NEW_LINE)
            .orEmpty()
    }
}
