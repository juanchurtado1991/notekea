package app.notekea.autotest

import app.notekea.editor.domain.AttachmentPicker

class ScriptedAttachmentPicker : AttachmentPicker {
    var nextPick: String? = null

    override suspend fun pickFile(): String? = nextPick
}
