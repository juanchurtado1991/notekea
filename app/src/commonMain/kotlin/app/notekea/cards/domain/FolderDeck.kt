package app.notekea.cards.domain

import app.notekea.core.notes.domain.RelativePath

/** The cards of the notes of a top-level [folder] (the vault's root for notes kept there), [due] of them today. */
data class FolderDeck(
    val folder: RelativePath,
    val due: Int
)
