package app.notekea.di

import app.notekea.core.di.coreModule
import app.notekea.core.notes.di.coreNotesModule
import app.notekea.core.platform.di.platformModule
import app.notekea.feature.ai.di.modelsModule
import app.notekea.feature.cards.di.cardsModule
import app.notekea.feature.charts.di.chartsModule
import app.notekea.feature.chat.di.chatModule
import app.notekea.feature.clips.di.clipsModule
import app.notekea.feature.connections.di.connectionsModule
import app.notekea.feature.documents.di.documentsModule
import app.notekea.feature.editor.di.editorModule
import app.notekea.feature.graph.di.graphModule
import app.notekea.feature.meetings.di.meetingsModule
import app.notekea.feature.query.di.queryModule
import app.notekea.feature.search.di.searchModule
import app.notekea.feature.settings.di.settingsModule
import app.notekea.feature.suggestions.di.suggestionsModule
import app.notekea.feature.sync.di.syncModule
import app.notekea.feature.tasks.di.tasksModule
import app.notekea.feature.templates.di.templatesModule
import app.notekea.feature.tree.di.treeModule
import app.notekea.feature.vault.di.vaultModule
import app.notekea.shell.di.shellModule
import org.koin.dsl.module

val appModule = module {
    includes(
        coreModule,
        platformModule,
        coreNotesModule,
        editorModule,
        treeModule,
        searchModule,
        settingsModule,
        connectionsModule,
        graphModule,
        modelsModule,
        chatModule,
        queryModule,
        tasksModule,
        templatesModule,
        shellModule,
        syncModule,
        documentsModule,
        clipsModule,
        cardsModule,
        chartsModule,
        meetingsModule,
        suggestionsModule,
        vaultModule
    )
}
