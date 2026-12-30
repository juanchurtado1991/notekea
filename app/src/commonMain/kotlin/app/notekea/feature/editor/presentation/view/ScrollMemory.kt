package app.notekea.feature.editor.presentation.view

import app.notekea.core.common.files.RelativePath

class ScrollMemory {
    private val places = mutableMapOf<RelativePath, Place>()

    fun of(path: RelativePath): Place = places[path] ?: Place()

    fun keep(path: RelativePath, place: Place) {
        places[path] = place
    }

    data class Place(val item: Int = 0, val offset: Int = 0)
}
