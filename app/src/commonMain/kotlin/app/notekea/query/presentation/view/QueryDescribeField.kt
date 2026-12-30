package app.notekea.query.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.designsystem.components.fields.NotekeaPromptField
import app.notekea.resources.Res
import app.notekea.resources.query_describe
import app.notekea.resources.query_describe_fill
import app.notekea.resources.query_describe_wait
import org.jetbrains.compose.resources.stringResource

/**
 * "Describe what you want": a plain-words request the local model turns into the rules below, which stay to be checked
 * before the table is trusted. Enter fills them.
 */
@Composable
internal fun QueryDescribeField(
    isDescribing: Boolean,
    onDescribe: (String) -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    var request by rememberSaveable { mutableStateOf("") }

    NotekeaPromptField(
        request,
        { request = it },
        stringResource(Res.string.query_describe),
        stringResource(Res.string.query_describe_fill),
        stringResource(Res.string.query_describe_wait),
        isDescribing,
        request.isNotBlank() && !isDescribing,
        { onDescribe(request.trim()) },
        onStop,
        modifier,
        true
    )
}
