package app.notekea.autotest

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class QuitRequest {
    var isRequested by mutableStateOf(false)
        private set
    var whileClosed: () -> Unit = {}
        private set

    fun request(whileClosed: () -> Unit) {
        this.whileClosed = whileClosed
        isRequested = true
    }
}
