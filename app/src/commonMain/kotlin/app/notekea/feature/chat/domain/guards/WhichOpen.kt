package app.notekea.feature.chat.domain.guards

import app.notekea.feature.chat.domain.frame.FrameOffer
import app.notekea.feature.chat.domain.turn.Chosen

internal class WhichOpen(val choices: Map<String, Chosen>, val isCut: Boolean) {
    companion object {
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
