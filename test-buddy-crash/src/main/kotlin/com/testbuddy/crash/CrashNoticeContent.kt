package com.testbuddy.crash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/**
 * What the crash notice says: the app must close, its work is saved first, where the report is, and the actions: Copy
 * details, Report on GitHub when the app has a form, and Close, the primary one, placed as the platform orders dialog
 * buttons ([CrashConfig.isCloseLast]). The text scrolls when it does not fit; the buttons are always shown.
 */
@Composable
internal fun CrashNoticeContent(
    crash: CrashReport,
    config: CrashConfig,
    onCopy: () -> Unit,
    onReport: (url: String) -> Unit,
    onClose: () -> Unit
) {
    var isCopied by remember(crash) { mutableStateOf(false) }

    val texts = config.texts

    Surface(
        Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier.padding(24.dp),
            Arrangement.spacedBy(12.dp)
        ) {
            // The text scrolls and the buttons stay under it, so a large text size never pushes them out of the window.
            Column(
                Modifier
                    .weight(
                        weight = 1f
                    ).verticalScroll(rememberScrollState()),
                Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    texts.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.error
                )

                Text(texts.message, style = MaterialTheme.typography.bodyMedium)

                ReportLocation(texts, crash.path)
            }

            Row(
                Modifier.fillMaxWidth(),
                Arrangement.spacedBy(8.dp)
            ) {
                if (!config.isCloseLast) {
                    Button(onClose) { Text(texts.close) }
                }

                OutlinedButton({
                    onCopy().also { isCopied = true }
                }) { Text(texts.copy) }

                config.issueFormUrl?.let { url ->
                    OutlinedButton({ onReport(url) }) { Text(texts.report) }
                }

                Spacer(Modifier.weight(1f))

                if (config.isCloseLast) {
                    Button(onClose) { Text(texts.close) }
                }
            }

            if (isCopied) {
                Text(texts.copied, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** Where the report was saved, selectable, or that it could not be (it can still be copied). */
@Composable
private fun ReportLocation(texts: CrashTexts, path: String?) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    if (path == null) {
        Text(texts.notSaved, style = MaterialTheme.typography.bodySmall, color = muted)
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(texts.saved, style = MaterialTheme.typography.bodySmall, color = muted)

        SelectionContainer {
            Text(
                path,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = muted
            )
        }
    }
}
