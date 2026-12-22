package com.testbuddy.app

import com.testbuddy.ManualReason
import com.testbuddy.TesterLanguage

/** The manager's own words, in the suite's [TesterLanguage]; read through [LocalTesterTexts]. */
internal class TesterTexts(
    val tabAutomatic: String,
    val tabManual: String,
    val tabReport: String,
    val noManualCases: String,
    val testDataLine: (data: String) -> String,
    val passedMark: String,
    val failedMark: String,
    val caseOf: (index: Int, count: Int) -> String,
    val previousCase: String,
    val skipCase: String,
    val stepOf: (step: Int, count: Int) -> String,
    val restartApp: (appName: String) -> String,
    val back: String,
    val done: String,
    val doneNextStep: String,
    val reasonEyes: String,
    val reasonSystem: String,
    val reasonPackaged: String,
    val reasonCostly: String,
    val passed: String,
    val failed: String,
    val saveAndNext: String,
    val backToSteps: String,
    val shouldHaveSeen: String,
    val whatDidYouSee: String,
    val screenshotAdded: String,
    val addScreenshot: String,
    val lastStepsAdded: String,
    val testData: String,
    val freshCopyOf: (name: String) -> String,
    val openDataHint: (appName: String) -> String,
    val skippedNeed: (count: Int, missing: String) -> String,
    val copied: String,
    val copyReport: String,
    val openReportFolder: String,
    val sendReport: String,
    val sendReportHint: String,
    val automaticTests: String,
    val automaticIntro: (total: Int) -> String,
    val startAutomatic: String,
    val keepUsing: String,
    val stop: String,
    val runningTests: String,
    val doneOf: (done: Int, total: Int) -> String,
    val now: String,
    val starting: String,
    val recent: String,
    val runAgain: String,
    val nextManual: String,
    val allPassed: String,
    val automaticDone: String,
    val failuresInReport: String,
    val passedCount: (count: Int) -> String,
    val failedCount: (count: Int) -> String,
    val toGo: (count: Int) -> String,
    val minutesLeft: (minutes: Long) -> String
) {
    fun hint(reason: ManualReason): String = when (reason) {
        ManualReason.EYES -> reasonEyes
        ManualReason.SYSTEM -> reasonSystem
        ManualReason.PACKAGED -> reasonPackaged
        ManualReason.COSTLY -> reasonCostly
    }

    companion object {
        fun of(language: TesterLanguage): TesterTexts = when (language) {
            TesterLanguage.ENGLISH -> English
            TesterLanguage.SPANISH -> Spanish
        }

        val English = TesterTexts(
            "Automatic",
            "Manual",
            "Report",
            "There are no manual cases.",
            { "Test data: a fresh copy of $it" },
            " · passed",
            " · failed",
            { index, count -> "Case $index of $count" },
            "‹ Previous case",
            "Skip this case ›",
            { step, count -> "STEP $step OF $count" },
            { "Restart $it for this case" },
            "‹ Back",
            "Done ›",
            "Done, next step ›",
            "Needs your eyes",
            "Uses your system",
            "Uses the installed app",
            "Checked by hand",
            "Passed",
            "Failed",
            "Save and go to the next case",
            "‹ Back to the steps",
            "YOU SHOULD HAVE SEEN",
            "What did you see?",
            "Screenshot added",
            "Add a screenshot",
            "Your last steps in the app are added for you.",
            "TEST DATA",
            { "This case uses a fresh copy of $it:" },
            {
                "Open that folder in $it. Each case starts from a new copy, so what you changed in an earlier " +
                    "case is gone."
            },
            { count, missing -> "$count skipped: they need $missing." },
            "Copied",
            "Copy report",
            "Open the Report folder",
            "Send the report",
            "Copy it into a message to whoever asked you to test, with the pictures of the Report folder.",
            "Automatic tests",
            {
                "$it cases check the app on their own, on copies of the test data, out of sight. It takes a while " +
                    "and you can keep using the computer."
            },
            "Start the automatic tests",
            "You can keep using the computer.",
            "Stop",
            "Running tests",
            { done, total -> "$done of $total" },
            "NOW",
            "Starting…",
            "RECENT",
            "Run again",
            "Next: manual cases ›",
            "All automatic tests passed",
            "Automatic tests done",
            "The failures go in the report: there is nothing to do about them now.",
            { "✓ $it passed" },
            { "✕ $it failed" },
            { "$it to go" },
            { " · about $it minute${if (it == 1L) "" else "s"} left" }
        )

        val Spanish = TesterTexts(
            "Automáticos",
            "Manuales",
            "Reporte",
            "No hay casos manuales.",
            { "Datos de prueba: una copia nueva de $it" },
            " · pasó",
            " · falló",
            { index, count -> "Caso $index de $count" },
            "‹ Caso anterior",
            "Saltar este caso ›",
            { step, count -> "PASO $step DE $count" },
            { "Reiniciar $it para este caso" },
            "‹ Atrás",
            "Listo ›",
            "Listo, siguiente paso ›",
            "Necesita tus ojos",
            "Usa tu sistema",
            "Usa la app instalada",
            "Se revisa a mano",
            "Pasó",
            "Falló",
            "Guardar e ir al siguiente caso",
            "‹ Volver a los pasos",
            "DEBERÍAS HABER VISTO",
            "¿Qué viste?",
            "Captura agregada",
            "Agregar una captura",
            "Tus últimos pasos en la app se agregan solos.",
            "DATOS DE PRUEBA",
            { "Este caso usa una copia nueva de $it:" },
            {
                "Abre esa carpeta en $it. Cada caso empieza con una copia nueva, así que lo que cambiaste en un " +
                    "caso anterior ya no está."
            },
            { count, missing -> "$count omitidos: necesitan $missing." },
            "Copiado",
            "Copiar el reporte",
            "Abrir la carpeta Report",
            "Enviar el reporte",
            "Cópialo en un mensaje para quien te pidió probar, con las imágenes de la carpeta Report.",
            "Pruebas automáticas",
            {
                "$it casos revisan la app solos, con copias de los datos de prueba, sin que se vean. Tarda un rato " +
                    "y puedes seguir usando la computadora."
            },
            "Empezar las pruebas automáticas",
            "Puedes seguir usando la computadora.",
            "Detener",
            "Corriendo pruebas",
            { done, total -> "$done de $total" },
            "AHORA",
            "Empezando…",
            "RECIENTES",
            "Correr de nuevo",
            "Siguiente: casos manuales ›",
            "Todas las pruebas automáticas pasaron",
            "Pruebas automáticas terminadas",
            "Los fallos van al reporte: no tienes que hacer nada con ellos ahora.",
            { "✓ $it pasaron" },
            { "✕ $it fallaron" },
            { "faltan $it" },
            { " · faltan unos $it minuto${if (it == 1L) "" else "s"}" }
        )
    }
}
