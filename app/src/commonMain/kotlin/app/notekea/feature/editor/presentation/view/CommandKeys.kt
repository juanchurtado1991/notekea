package app.notekea.feature.editor.presentation.view

import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed

internal val KeyEvent.hasCommandKey: Boolean
    get() =
        isCtrlPressed || isAltPressed || isMetaPressed
