package app.notekea.core.notes.domain.templates

import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.notes.domain.nameKeyOf

class Templates {
    private val comparator = NaturalNameComparator()

    fun listing(tree: VaultTree, settings: TemplateSettings): TemplateListing {
        val wanted = RelativePath(settings.folder)

        val folder = if (wanted.isRoot) {
            wanted
        } else {
            tree.folders.firstOrNull { nameKeyOf(it.value) == nameKeyOf(wanted.value) }
                ?: return TemplateListing.NoFolder
        }

        val templates = tree.notes.keys.filter {
            it.isWithin(folder) && it != folder
        }

        return TemplateListing.Found(templates.sortedWith { a, b -> comparator.compare(a.value, b.value) })
    }

    fun isTemplate(path: RelativePath, folder: String?): Boolean {
        val templates = RelativePath(folder.orEmpty().trim(RelativePath.SEPARATOR.single()))
        return !templates.isRoot && path.isWithinNamed(templates)
    }

    fun nameOf(template: RelativePath, settings: TemplateSettings): String {
        val inside = template.insideNamed(RelativePath(settings.folder))
        return RelativePath.withoutMarkdownExtension(inside ?: template.value)
    }
}
