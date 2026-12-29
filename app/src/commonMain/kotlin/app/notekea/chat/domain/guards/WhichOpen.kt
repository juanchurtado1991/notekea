package app.notekea.chat.domain.guards

import app.notekea.chat.domain.frame.FrameOffer
import app.notekea.chat.domain.turn.Chosen

/** What the person is asked to choose between: what each option stands for, and whether more fit ([isCut]). */
internal class WhichOpen(val choices: Map<String, Chosen>, val isCut: Boolean) {
    companion object {
        /** What is asked of those [marked]: nothing when none is, or the only one is of those [touched]. */
        fun of(
            marked: List<Chosen>,
            touched: List<Chosen>,
            today: String,
            labelOf: (Chosen) -> String
        ): WhichOpen? {
            val open = if (marked.size == 1 && marked.single() !in touched) marked + touched.first() else marked
            if (open.size < 2) return null

            val labels = open.associateWith(labelOf)
            val offered = FrameOffer.of(open, today) { labels.getValue(it) }
            return WhichOpen(offered.associateBy { labels.getValue(it) }, offered.size < open.size)
        }
    }
}
