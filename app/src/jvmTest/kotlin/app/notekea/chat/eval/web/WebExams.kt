package app.notekea.chat.eval.web

/** The web exams (`docs/eval-web-blind.md`), each written and checked blind. */
internal object WebExams {
    val all = listOf(
        WebExamNurseTriathlon.exam,
        WebExamHomebuyerAustin.exam,
        WebExamGamedevMontreal.exam,
        WebExamRetireeLisbon.exam,
        WebExamBeekeeperOaxaca.exam,
        WebExamPharmacistSantiago.exam,
        WebExamCoffeeFarmer.exam,
        WebExamStudentBerlin.exam,
        WebExamParentSydney.exam,
        WebExamTeacherBogota.exam,
        WebExamMusicianQuito.exam,
        WebExamRunnerToronto.exam,
        WebExamVetCdmx.exam,
        WebExamFarmerIowa.exam,
        WebExamChefBuenosAires.exam,
        WebExamMechanicManchester.exam,
        WebExamArchitectBarcelona.exam,
        WebExamEngineerBangalore.exam,
        WebExamBakerGuadalajara.exam,
        WebExamDentistLima.exam,
        WebExamGuideMendoza.exam,
        WebExamClimberBoulder.exam,
        WebExamCookSanJuan.exam,
        WebExamLawyerMadrid.exam,
        WebExamFloristMedellin.exam,
        WebExamMidwifeDublin.exam,
        WebExamEngineerHouston.exam,
        WebExamStudentAuckland.exam,
        WebExamTeacherSanDiego.exam,
        WebExamPhotographerCapeTown.exam,
        WebExamPhysioSevilla.exam,
        WebExamPilotMiami.exam,
        WebExamDadChicago.exam,
        WebExamFishermanValparaiso.exam,
        WebExamLibrarianEdinburgh.exam,
        WebExamGardenerMelbourne.exam,
        WebExamYogaMontevideo.exam,
        WebExamElectricianPanama.exam,
        WebExamAccountantVancouver.exam,
        WebExamGuideCusco.exam,
        WebExamStreamerLondon.exam,
        WebExamTeacherSanJose.exam,
        WebExamCeramicistPuebla.exam,
        WebExamCarpenterAsuncion.exam,
        WebExamAnalystSingapore.exam,
        WebExamChemistSantoDomingo.exam,
        WebExamDoctorNairobi.exam,
        WebExamRetireeMalaga.exam,
        WebExamTruckerDallas.exam,
        WebExamBakerLaPaz.exam
    )

    val unsealed: List<WebExam> get() = all.filterNot { it.isSealed }

    /** Ten of the unsealed exams, the same ten for the same [seed]. */
    fun sampleOf(seed: Long): List<WebExam> = unsealed
        .shuffled(random = kotlin.random.Random(seed = seed))
        .take(n = SAMPLE)

    val sealed: List<WebExam> get() = all.filter { it.isSealed }

    private const val SAMPLE = 10
}
