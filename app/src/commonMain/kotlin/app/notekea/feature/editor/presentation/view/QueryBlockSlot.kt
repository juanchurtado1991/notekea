package app.notekea.feature.editor.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

val LocalQueryBlock = compositionLocalOf<(@Composable (String, String) -> Unit)?> { null }
