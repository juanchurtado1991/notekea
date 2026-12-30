package app.notekea.autotest

import app.notekea.feature.editor.domain.attachments.AttachmentPicker

class ScriptedAttachmentPicker : AttachmentPicker {
    var nextPick: String? = null

    override suspend fun pickFile(): String? = nextPick
}
