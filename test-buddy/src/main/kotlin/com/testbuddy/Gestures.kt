package com.testbuddy

import androidx.compose.ui.test.KeyInjectionScope
import androidx.compose.ui.test.MouseInjectionScope
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import javax.swing.SwingUtilities

public fun SemanticsNodeInteraction.sendClick() {
    onUiThread { performClick() }
}

public fun SemanticsNodeInteraction.sendMouse(gesture: MouseInjectionScope.() -> Unit) {
    onUiThread { performMouseInput(gesture) }
}

public fun SemanticsNodeInteraction.sendKeys(gesture: KeyInjectionScope.() -> Unit) {
    onUiThread { performKeyInput(gesture) }
}

/**
 * Compose lays the window out for a gesture on the thread that sends it, while the app writes on the UI thread: sent
 * from there, as a person's gesture is, a list never changes in the middle of its layout.
 */
internal fun onUiThread(action: () -> Unit) {
    if (SwingUtilities.isEventDispatchThread()) return action()
    var result = Result.success(Unit)
    SwingUtilities.invokeAndWait { result = runCatching(action) }
    result.getOrThrow()
}
