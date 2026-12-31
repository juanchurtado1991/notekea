package app.notekea.autotest

import app.notekea.autotest.cases.freeUseCase
import app.notekea.autotest.cases.generalCases
import app.notekea.autotest.cases.m1.attachmentCases
import app.notekea.autotest.cases.m1.bookmarkCases
import app.notekea.autotest.cases.m1.dailyCases
import app.notekea.autotest.cases.m1.editorCases
import app.notekea.autotest.cases.m1.editorTableCases
import app.notekea.autotest.cases.m1.editorViewCases
import app.notekea.autotest.cases.m1.embedCases
import app.notekea.autotest.cases.m1.formattingCases
import app.notekea.autotest.cases.m1.memoryCases
import app.notekea.autotest.cases.m1.outlineCases
import app.notekea.autotest.cases.m1.paneCases
import app.notekea.autotest.cases.m1.platformCases
import app.notekea.autotest.cases.m1.propertyCases
import app.notekea.autotest.cases.m1.quickSwitcherCases
import app.notekea.autotest.cases.m1.searchCases
import app.notekea.autotest.cases.m1.tabCases
import app.notekea.autotest.cases.m1.taskCases
import app.notekea.autotest.cases.m1.templateCases
import app.notekea.autotest.cases.m1.themeCases
import app.notekea.autotest.cases.m1.treeCases
import app.notekea.autotest.cases.m1.treeChangeCases
import app.notekea.autotest.cases.m1.vaultCases
import app.notekea.autotest.cases.m1.workspaceLookCases
import app.notekea.autotest.cases.m2.appearanceCases
import app.notekea.autotest.cases.m2.backlinksCases
import app.notekea.autotest.cases.m2.graphCases
import app.notekea.autotest.cases.m2.hybridSearchCases
import app.notekea.autotest.cases.m2.indexCases
import app.notekea.autotest.cases.m2.queryCases
import app.notekea.autotest.cases.m2.relatedCases
import app.notekea.autotest.cases.m2.vaultTaskCases
import app.notekea.autotest.cases.m3.actionCases
import app.notekea.autotest.cases.m3.chatCases
import app.notekea.autotest.cases.m3.chatReopenedCases
import app.notekea.autotest.cases.m3.modelManagerCases
import app.notekea.autotest.cases.m4.agentCases
import app.notekea.autotest.cases.m4.chartCases
import app.notekea.autotest.cases.m4.chatMemoryCases
import app.notekea.autotest.cases.m4.chatTalkCases
import app.notekea.autotest.cases.m4.importCases
import app.notekea.autotest.cases.m4.keptHereCases
import app.notekea.autotest.cases.m4.largeFileCases
import app.notekea.autotest.cases.m4.loopCases
import app.notekea.autotest.cases.m4.missingFilesCases
import app.notekea.autotest.cases.m4.unknownPendingCases
import app.notekea.autotest.cases.m4.repairCases
import app.notekea.autotest.cases.m4.sourceCases
import app.notekea.autotest.cases.m4.suggestionCases
import app.notekea.autotest.cases.m4.syncCases
import app.notekea.autotest.cases.m4.videoCases
import app.notekea.autotest.cases.m5.meetingCases
import app.notekea.autotest.cases.m5.onboardingCases
import app.notekea.autotest.cases.m5.settingsCases
import com.testbuddy.Suite
import com.testbuddy.TesterLanguage
import com.testbuddy.only
import com.testbuddy.testBuddy
import java.nio.file.Files

object NotekeaSuite {
    private const val APP_NAME = "Notekea"
    private const val VERSION_PROPERTY = "notekea.version"
    private const val DEVELOPMENT_VERSION = "development"
    private const val WINDOW_WIDTH = 1280
    private const val WINDOW_HEIGHT = 800
    private const val LOG_LINES = 50
    private const val CASES_PROPERTY = "notekea.autotest.cases"

    val suite: Suite by lazy {
        testBuddy(
            APP_NAME,
            System.getProperty(VERSION_PROPERTY) ?: DEVELOPMENT_VERSION,
            TesterLanguage.SPANISH
        ) {
            launch { folders -> NotekeaCase(folders) }

            data(SmokeData.folder)

            openDataHint(
                "Para abrirla en Notekea: haz clic en Abrir otra bóveda abajo a la izquierda (si hay una " +
                    "bóveda abierta), luego en Abrir carpeta…, ve a esa carpeta y elígela. Cada caso empieza con " +
                    "una copia nueva, así que lo que cambiaste en un caso anterior ya no está."
            )

            window(WINDOW_WIDTH, WINDOW_HEIGHT)

            diagnostics { recentLog() }

            generalCases()
            platformCases()
            themeCases()
            vaultCases()
            treeCases()
            treeChangeCases()
            editorCases()
            editorViewCases()
            editorTableCases()
            quickSwitcherCases()
            searchCases()
            taskCases()
            attachmentCases()
            outlineCases()
            dailyCases()
            tabCases()
            paneCases()
            templateCases()
            bookmarkCases()
            propertyCases()
            workspaceLookCases()
            embedCases()
            formattingCases()
            memoryCases()
            appearanceCases()
            indexCases()
            relatedCases()
            backlinksCases()
            hybridSearchCases()
            graphCases()
            queryCases()
            vaultTaskCases()
            modelManagerCases()
            chatCases()
            chatReopenedCases()
            actionCases()
            syncCases()
            importCases()
            repairCases()
            largeFileCases()
            missingFilesCases()
            keptHereCases()
            unknownPendingCases()
            loopCases()
            chatMemoryCases()
            sourceCases()
            videoCases()
            chartCases()
            suggestionCases()
            onboardingCases()
            settingsCases()
            meetingCases()
            agentCases()
            chatTalkCases()
            freeUseCase()
        }
    }

    fun selected(): Suite = suite.only(
        System
            .getProperty(CASES_PROPERTY)
            .orEmpty()
            .split(",")
            .map(String::trim)
            .filter(String::isNotEmpty)
    )

    private fun recentLog(): String? {
        val log = QaAppData
            .current()
            .resolve("logs")
            .resolve("notekea.log")

        if (!Files.isRegularFile(log)) return null

        return "Notekea's recent log:\n" +
            Files
                .readAllLines(log)
                .takeLast(n = LOG_LINES)
                .joinToString("\n")
    }
}
