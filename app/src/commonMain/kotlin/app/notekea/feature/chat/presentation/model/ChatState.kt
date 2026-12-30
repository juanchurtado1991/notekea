package app.notekea.feature.chat.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.llm.domain.ModelSize
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.context.AttachedFile
import app.notekea.feature.chat.domain.context.WorkContext

data class ChatState(
    val entries: List<ChatEntry> = emptyList(),
    val question: String = "",
    val scope: ChatScope = ChatScope.VAULT,
    val model: ModelReadiness = ModelReadiness.CHECKING,
    val tier: ModelSize? = null,
    val contextUsage: Float = 0f,
    val isCompacting: Boolean = false,
    val isIndexReady: Boolean = false,
    val noteName: String? = null,
    val folderName: String? = null,
    val working: WorkContext? = null,
    val isPlaceShared: Boolean = false,
    val isSelectedHidden: Boolean = false,
    val folders: List<RelativePath> = emptyList(),
    val attached: AttachedFile? = null,
    val isDropping: Boolean = false,
    val isReading: Boolean = false,
    val attachProblem: AttachProblem? = null,
    val isMemoryUnwritten: Boolean = false,
    val pasted: List<String> = emptyList()
) {
    val isAnswering: Boolean get() = entries.lastOrNull()?.isAnswering == true

    val shared: WorkContext?
        get() {
            val context = working ?: return null
            val isSelectionShared = context.selected != null && !isSelectedHidden
            if (!isPlaceShared && !isSelectionShared) return null
            return if (isSelectedHidden) context.copy(selected = null) else context
        }

    val canSend: Boolean
        get() =
            question.isNotBlank() &&
                !isAnswering &&
                model == ModelReadiness.READY &&
                isIndexReady &&
                !isReading
}
