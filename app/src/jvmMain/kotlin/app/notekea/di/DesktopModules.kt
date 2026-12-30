package app.notekea.di

import app.notekea.core.embedding.di.embeddingModule
import app.notekea.core.logging.di.loggingModule
import app.notekea.core.notes.di.jvmCoreNotesModule
import app.notekea.core.platform.di.jvmPlatformModule
import app.notekea.feature.ai.di.jvmModelsModule
import app.notekea.feature.chat.di.jvmChatModule
import app.notekea.feature.clips.di.jvmClipsModule
import app.notekea.feature.documents.di.jvmDocumentsModule
import app.notekea.feature.editor.di.jvmEditorModule
import app.notekea.feature.meetings.di.jvmMeetingsModule
import app.notekea.feature.settings.di.jvmSettingsModule
import app.notekea.feature.sync.di.jvmSyncModule
import app.notekea.feature.tree.di.jvmTreeModule
import app.notekea.feature.vault.di.jvmVaultModule
import org.koin.core.module.Module

val desktopModules: List<Module> = listOf(
    appModule,
    loggingModule,
    embeddingModule,
    jvmPlatformModule,
    jvmCoreNotesModule,
    jvmTreeModule,
    jvmEditorModule,
    jvmModelsModule,
    jvmChatModule,
    jvmSettingsModule,
    jvmSyncModule,
    jvmDocumentsModule,
    jvmClipsModule,
    jvmMeetingsModule,
    jvmVaultModule,
    jvmPostersModule
)
