package app.notekea.core.presentation

import javax.swing.SwingUtilities

/** Compose resumes some effects on the AWT event thread, so scenes rendered from the test thread fail at random. */
object UiThread {
    fun run(block: () -> Unit) {
        var failure: Throwable? = null

        SwingUtilities.invokeAndWait {
            try {
                block()
            } catch (throwable: Throwable) {
                failure = throwable
            }
        }

        failure?.let {
            throw it
        }
    }
}
