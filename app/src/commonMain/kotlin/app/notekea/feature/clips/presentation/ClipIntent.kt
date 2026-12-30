package app.notekea.feature.clips.presentation

import app.notekea.core.common.files.RelativePath

sealed interface ClipIntent {
    data object OnOpen : ClipIntent

    data class OnUrlChange(val url: String) : ClipIntent

    data object OnClip : ClipIntent

    data object OnClipPage : ClipIntent

    data object OnClipSection : ClipIntent

    data object OnClipAll : ClipIntent

    data class OnClipDeep(val levels: Int) : ClipIntent

    data class OnUpdate(val path: RelativePath, val isShown: Boolean = true) : ClipIntent

    data object OnUpdateShow : ClipIntent

    data object OnUpdateDismiss : ClipIntent

    data object OnDismiss : ClipIntent
}
