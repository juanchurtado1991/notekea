package app.notekea.feature.tree.presentation.view

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notekea.core.common.files.RelativePath

internal class TreeDragState {
    var dragged by mutableStateOf<RelativePath?>(null)
        private set

    var target by mutableStateOf<RelativePath?>(null)

    var y = 0f

    fun start(path: RelativePath, at: Float) {
        dragged = path
        y = at
    }

    fun end() {
        dragged = null
        target = null
    }
}
