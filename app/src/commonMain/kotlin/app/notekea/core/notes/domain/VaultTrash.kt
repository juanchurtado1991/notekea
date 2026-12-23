package app.notekea.core.notes.domain

/** The vault's own trash, the folder Obsidian uses too; the vault's tree hides it. */
object VaultTrash {
    const val NAME = ".trash"
    val PATH = RelativePath(NAME)
}
