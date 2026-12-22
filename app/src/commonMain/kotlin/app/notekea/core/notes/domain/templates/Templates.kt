package app.notekea.core.notes.domain.templates

import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree

/**
 * Templates as Obsidian sees them: every note under [TemplateSettings.folder], named by its path inside it without
 * `.md`.
 */
class Templates {
    private val comparator = NaturalNameComparator()

    fun listing(tree: VaultTree, settings: TemplateSettings): TemplateListing {
        val wanted = RelativePath(settings.folder)

        // The vault's own folder of that name, whatever its case: "Templates" for the default "templates".
        val folder = if (wanted.isRoot) {
            wanted
        } else {
            tree.folders.firstOrNull { it.value.equals(wanted.value, true) }
                ?: return TemplateListing.NoFolder
        }

        val templates = tree.notes.keys.filter {
            it.isWithin(folder) && it != folder
        }

        return TemplateListing.Found(
            templates.sortedWith { a, b -> comparator.compare(a.value, b.value) }
        )
    }

    /** `Meeting notes`, or `Work/Weekly review` in a subfolder. */
    fun nameOf(template: RelativePath, settings: TemplateSettings): String {
        val inside = if (settings.folder.isEmpty()) {
            template.value
        } else {
            template.value.removePrefix(settings.folder + RelativePath.SEPARATOR)
        }

        return inside.removeSuffix(RelativePath.MARKDOWN_EXTENSION)
    }
}
