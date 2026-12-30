package app.notekea.cards.domain

import app.notekea.core.notes.domain.RelativePath

data class FolderDeck(val folder: RelativePath, val due: Int)
