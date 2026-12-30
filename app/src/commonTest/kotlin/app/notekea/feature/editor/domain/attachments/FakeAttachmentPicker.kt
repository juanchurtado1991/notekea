package app.notekea.feature.editor.domain.attachments

import kotlinx.coroutines.CompletableDeferred

class FakeAttachmentPicker(var picked: String? = null) : AttachmentPicker {
    var opened = 0
    var closes: CompletableDeferred<Unit>? = null

    override suspend fun pickFile(): String? {
        opened++
        closes?.await()
        return picked
    }
}
