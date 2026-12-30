package app.notekea.feature.chat.data

import app.notekea.core.common.AppDispatchers
import app.notekea.feature.chat.domain.replies.HelpGuide
import app.notekea.feature.chat.domain.replies.HelpGuideSource
import app.notekea.resources.Res
import kotlinx.coroutines.withContext

class BundledHelpGuideSource(private val dispatchers: AppDispatchers) : HelpGuideSource {
    private var guide: HelpGuide? = null

    override suspend fun load(): HelpGuide = guide ?: withContext(context = dispatchers.io) {
        HelpGuide.of(Res.readBytes(GUIDE_PATH).decodeToString())
    }.also { guide = it }

    companion object {
        const val GUIDE_PATH = "files/guide/guide.md"
    }
}
