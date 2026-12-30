package com.testbuddy.crash

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.WindowExceptionHandler
import androidx.compose.ui.window.WindowExceptionHandlerFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.awt.event.WindowEvent
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.swing.SwingUtilities

/** Closing the crash notice closes the failed window the usual way, so the app saves the person's work. */
public class CrashBuddy(
    public val config: CrashConfig,
    private val onError: (Throwable) -> Unit = {},
    private val record: (Throwable, String) -> CrashReport = { error, thread ->
        CrashReports.record(config, error, thread)
    },
    private val fallback: (CrashReport) -> Unit = { SwingCrashNotice(config = config).show(it) },
    private val later: (() -> Unit) -> Unit = { SwingUtilities.invokeLater(it) }
) {
    private val mutableCrash = MutableStateFlow<CrashReport?>(null)
    private val failedWindow = AtomicReference<Any?>(null)
    private val closeFailedWindow = AtomicReference<(() -> Unit)?>(null)
    private val hasFallenBack = AtomicBoolean(false)
    private val isNoticeShown = AtomicBoolean(false)

    public val crash: StateFlow<CrashReport?> = mutableCrash.asStateFlow()

    public fun installThreadHandler() {
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            keep(error, thread.name)
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    public fun windowExceptionHandlers(): WindowExceptionHandlerFactory = WindowExceptionHandlerFactory { window ->
        WindowExceptionHandler { error ->
            onWindowCrash(
                error,
                Thread.currentThread().name,
                window
            ) { window.dispatchEvent(WindowEvent(window, WindowEvent.WINDOW_CLOSING)) }
        }
    }

    public fun onWindowCrash(
        error: Throwable,
        threadName: String,
        window: Any,
        closeWindow: () -> Unit
    ) {
        if (failedWindow.compareAndSet(null, window)) {
            closeFailedWindow.set(closeWindow)
            mutableCrash.value = keep(error, threadName)
            return
        }

        // The Swing notice is only for when the app's own could not show: one on screen is enough.
        val isHandled =
            failedWindow.get() === window ||
                isNoticeShown.get() ||
                !hasFallenBack.compareAndSet(false, true)

        if (isHandled) return

        val crash = mutableCrash.value ?: keep(error, threadName)

        later {
            fallback(crash)
            close()
        }
    }

    public fun onNoticeShown() {
        isNoticeShown.set(true)
    }

    public fun close() {
        closeFailedWindow.getAndSet(null)?.invoke()
    }

    private fun keep(error: Throwable, threadName: String): CrashReport {
        onError(error)

        return try {
            record(error, threadName)
        } catch (failure: Exception) {
            onError(failure)

            CrashReport(error.stackTraceToString(), null)
        }
    }
}
