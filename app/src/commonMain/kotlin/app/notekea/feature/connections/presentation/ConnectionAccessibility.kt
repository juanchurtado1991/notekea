package app.notekea.feature.connections.presentation

import androidx.compose.ui.semantics.CustomAccessibilityAction

internal fun connectionAction(label: String, onAction: () -> Unit) = CustomAccessibilityAction(label) {
    onAction()
    true
}
