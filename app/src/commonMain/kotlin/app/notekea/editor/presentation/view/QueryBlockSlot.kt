package app.notekea.editor.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

/**
 * How a note draws a query block, given by the vault's window since features do not know each other; without it the
 * block stays code. Gets the block's YAML and whole text.
 */
val LocalQueryBlock = compositionLocalOf<(@Composable (String, String) -> Unit)?> { null }
