package app.notekea.chat.domain.frame

/**
 * Which of the words [said] for the thing of a [reply] are those of the [candidates]' names, folders or titles in
 * another form: "recipes" of Recipe, but not "Luis" of Luisa. To [ask] is to ask the model, once at most, of every pair
 * alike.
 */
internal class NoteForms(
    private val reply: FrameCountReply,
    said: String,
    candidates: List<FrameCandidates.Candidate>,
    private val ask: suspend (pairs: Set<Pair<String, String>>) -> SameWords
) {
    private val alike = FrameGroups.alikeWords(said, candidates)

    /**
     * What the model says of them, null when it is not asked. It is only when it matters: when the code [reads] another
     * note with all those alike the same than with each apart. What it has [told] already is not asked again.
     */
    suspend fun toldFor(told: SameWords? = null, reads: (FrameCountReply) -> Any?): SameWords? {
        val isAsked = told == null && reads(replyWith(null)) != reads(reply.copy(same = SameWords.same(alike)))
        return if (isAsked) ask(alike) else told
    }

    /**
     * The reply with what the model [told]. When it was not asked, the words alike are taken as apart: the code would
     * read the same note with them the same, and nothing is settled by a word it does not know.
     */
    fun replyWith(told: SameWords?): FrameCountReply = reply.copy(same = told ?: SameWords.apart(alike))
}
