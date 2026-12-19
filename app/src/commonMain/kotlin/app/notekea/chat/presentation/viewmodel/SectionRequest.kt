package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.writing.ClipAsked
import app.notekea.chat.domain.writing.ClipRequest
import app.notekea.chat.domain.writing.SectionAsked

/**
 * The answer to the question of a page's links ([SectionAsked]) as the request the chat then acts on ([ClipRequest]):
 * a deep choice is counted first, and clipped once the person confirms the count.
 */
internal object SectionRequest {
    fun of(
        section: SectionAsked,
        isWhole: Boolean,
        isEvery: Boolean,
        depth: Int
    ): String = ClipRequest.of(
        url = section.url,
        asked = ClipAsked(
            isOnly = !isWhole,
            isSection = isWhole,
            isEvery = isEvery && depth <= 1,
            // Counted already: this is the yes to it.
            isCounted = depth > 1 && !section.isCounted,
            depth = depth
        )
    )
}
