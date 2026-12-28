package app.notekea.chat.domain.guards

import app.notekea.chat.domain.frame.FrameOffer
import app.notekea.chat.domain.turn.Chosen

/** What the person is asked to choose between: what each option stands for, and whether more fit ([isCut]). */
internal class WhichOpen(val choices: Map<String, Chosen>, val isCut: Boolean) {
    companion object {
        /**
         * What is asked of those [marked]: nothing when none is, or the only one is of those [touched]. The first of
         * [touched], which the turn was about to change, is always offered, marked or not.
         */
        fun of(
            marked: List<Chosen>,
            touched: List<Chosen>,
            today: String,
            labelOf: (Chosen) -> String
        ): WhichOpen? {
            val isTold = marked.size == 1 && marked.single() in touched
            if (marked.isEmpty() || isTold) return null

            val open = (marked + touched.take(1)).distinct()
            val labels = open.associateWith(labelOf)
            val offered = FrameOffer.of(open, today, touched) { labels.getValue(it) }
            return WhichOpen(offered.associateBy { labels.getValue(it) }, offered.size < open.size)
        }
    }
}
