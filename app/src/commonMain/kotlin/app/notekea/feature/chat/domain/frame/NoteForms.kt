package app.notekea.feature.chat.domain.frame

internal class NoteForms(
    private val reply: FrameCountReply,
    said: String,
    candidates: List<FrameCandidates.Candidate>,
    private val ask: suspend (pairs: Set<Pair<String, String>>) -> SameWords
) {
    private val alike = FrameGroups.alikeWords(said, candidates)

    suspend fun toldFor(told: SameWords? = null, reads: (FrameCountReply) -> Any?): SameWords? {
        val isAsked = told == null && reads(replyWith(null)) != reads(reply.copy(same = SameWords.same(alike)))
        return if (isAsked) ask(alike) else told
    }

    /** Words not asked about are taken as apart, so nothing is settled by a word the model did not confirm. */
    fun replyWith(told: SameWords?): FrameCountReply = reply.copy(same = told ?: SameWords.apart(alike))
}
