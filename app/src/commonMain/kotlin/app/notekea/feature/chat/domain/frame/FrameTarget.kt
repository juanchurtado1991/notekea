package app.notekea.feature.chat.domain.frame

import app.notekea.core.common.files.RelativePath

data class FrameTarget(
    val note: RelativePath,
    val entries: List<FrameEntry> = emptyList(),
    val offered: List<FrameEntry> = entries,
    val isGuessed: Boolean = false,
    val isCut: Boolean = false,
    val lines: CandidateLines = CandidateLines(entries)
) {
    internal companion object {
        fun openOn(
            note: RelativePath,
            open: List<FrameEntry>,
            lines: CandidateLines,
            today: String?
        ): FrameTarget {
            val offered = FrameOffer.of(open, today) { it.line }
            return FrameTarget(note, open, offered, isCut = offered.size < open.size, lines = lines)
        }
    }
}
