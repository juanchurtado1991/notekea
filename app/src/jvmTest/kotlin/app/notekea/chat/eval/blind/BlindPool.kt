package app.notekea.chat.eval.blind

/**
 * Fifty blind exams: ten are sealed and measured only at the end; a run measures ten of the others at random, and their
 * failures are read only by kind.
 */
internal object BlindPool {
    val all = BlindPoolFirst.all + BlindPoolSecond.all

    /** The exams a round samples from. */
    val unsealed: List<BlindExam> get() = all.filterNot { it.isSealed }

    /**
     * Ten unsealed exams, the same ten for the same [seed]; fewer [exams] take the first of those ten, so a quick check
     * compares with the same exams of a whole run.
     */
    fun sampleOf(seed: Long, exams: Int = SAMPLE): List<BlindExam> = unsealed
        .shuffled(random = kotlin.random.Random(seed))
        .take(exams.coerceIn(1, SAMPLE))

    val sealed: List<BlindExam> get() = all.filter { it.isSealed }

    const val SAMPLE = 10
}
