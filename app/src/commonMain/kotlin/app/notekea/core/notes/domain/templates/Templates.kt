package app.notekea.core.notes.domain.templates

import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree

/**
 * Which notes are templates, as Obsidian's Templates plugin sees them: every note in the
 * [TemplateSettings.folder] and its subfolders, named by its path inside that folder without `.md`.
 */
class Templates {
    private val comparator = NaturalNameComparator()

    fun listing(tree: VaultTree, settings: TemplateSettings): TemplateListing {
        val wanted = RelativePath(value = settings.folder)

        // The vault's own folder of that name, whatever its case: "Templates" for the default "templates".
        val folder = if (wanted.isRoot) {
            wanted
        } else {
            tree.folders.firstOrNull { it.value.equals(other = wanted.value, ignoreCase = true) }
                ?: return TemplateListing.NoFolder
        }

        val templates = tree.notes.keys.filter {
            it.isWithin(folder = folder) && it != folder
        }

        return TemplateListing.Found(
            templates = templates.sortedWith { a, b -> comparator.compare(a.value, b.value) }
        )
    }

    /** How [template] is named in the picker: `Meeting notes`, or `Work/Weekly review` in a subfolder. */
    fun nameOf(template: RelativePath, settings: TemplateSettings): String {
        val inside = if (settings.folder.isEmpty()) {
            template.value
        } else {
            template.value.removePrefix(prefix = settings.folder + RelativePath.SEPARATOR)
        }

        return inside.removeSuffix(suffix = RelativePath.MARKDOWN_EXTENSION)
    }
}
