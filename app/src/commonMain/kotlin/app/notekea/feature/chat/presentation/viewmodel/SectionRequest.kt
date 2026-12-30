package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.writing.ClipAsked
import app.notekea.feature.chat.domain.writing.ClipRequest
import app.notekea.feature.chat.domain.writing.SectionAsked

internal object SectionRequest {
    fun of(
        section: SectionAsked,
        isWhole: Boolean,
        isEvery: Boolean,
        depth: Int
    ): TurnTask {
        val asked = if (isWhole) {
            ClipAsked(
                isSection = true,
                isEvery = isEvery && depth <= 1,
                isCounted = depth > 1 && !section.isCounted,
                depth = depth
            )
        } else {
            ClipAsked(true)
        }

        return ClipRequest.of(section.url, asked)
    }
}
