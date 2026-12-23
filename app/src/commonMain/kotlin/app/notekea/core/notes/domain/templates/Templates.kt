package app.notekea.core.notes.domain.templates

import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.notes.domain.nameKeyOf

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
            tree.folders.firstOrNull { nameKeyOf(it.value) == nameKeyOf(wanted.value) }
                ?: return TemplateListing.NoFolder
        }

        val templates = tree.notes.keys.filter {
            it.isWithin(folder) && it != folder
        }

        return TemplateListing.Found(
            templates.sortedWith { a, b -> comparator.compare(a.value, b.value) }
        )
    }

    /** Whether [path] is in the templates' [folder], in any case; never when that is not set or the vault's root. */
    fun isTemplate(path: RelativePath, folder: String?): Boolean {
        val templates = RelativePath(folder.orEmpty().trim(RelativePath.SEPARATOR.single()))
        return !templates.isRoot && path.isWithinIgnoringCase(templates)
    }

    /** `Meeting notes`, or `Work/Weekly review` in a subfolder. */
    fun nameOf(template: RelativePath, settings: TemplateSettings): String {
        // By its length: the vault's folder may be written in another case than the settings'.
        val inside = template.value.drop(settings.folder.length).removePrefix(RelativePath.SEPARATOR)
        return RelativePath.withoutMarkdownExtension(inside)
    }
}
