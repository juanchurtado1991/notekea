package app.notekea.ai.presentation

import app.notekea.ai.domain.InstallSession
import app.notekea.ai.domain.ModelSize
import app.notekea.core.platform.domain.DialogButtonOrder

/**
 * Settings → AI model: the catalog's [models], the one [recommended] for this computer's [memoryGb], the [active]
 * one, the installation under way ([session]) and the [rerankerBytes] it adds. Only the [featured] size shows at
 * first; the others wait under "Other sizes", and those Notekea did not measure under "For powerful computers".
 */
data class ModelManagerState(
    val isLoading: Boolean = true,
    val hasLoadFailed: Boolean = false,
    /** Use or Delete failed: the models stay shown, with a line saying so. */
    val hasChangeFailed: Boolean = false,
    val memoryGb: Int = 0,
    val models: List<ModelRow> = emptyList(),
    val recommended: ModelSize? = null,
    val active: ModelSize? = null,
    val session: InstallSession? = null,
    val rerankerBytes: Long = 0,
    val isRerankerInstalled: Boolean = false,
    val folder: String = "",
    val isOtherSizesShown: Boolean = false,
    val isPowerfulShown: Boolean = false,
    val pendingDelete: ModelSize? = null,
    val buttonOrder: DialogButtonOrder = DialogButtonOrder.CANCEL_THEN_PRIMARY,
    val stacksAlertButtons: Boolean = false
) {
    /** The size shown first: the one in use, else the one installing, else the one recommended. */
    val featured: ModelSize? get() = active ?: session?.size ?: recommended
}
