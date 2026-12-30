package app.notekea.core.platform.di

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.time.CalendarLanguages
import app.notekea.core.common.time.LocalCalendar
import app.notekea.core.platform.data.CommandSystemAccent
import app.notekea.core.platform.data.CommandSystemMotion
import app.notekea.core.platform.data.DesktopLinkOpener
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.core.platform.data.JvmCalendarLanguages
import app.notekea.core.platform.data.JvmLocalCalendar
import app.notekea.core.platform.data.JvmSystemEnvironment
import app.notekea.core.platform.data.PortalSystemAppearance
import app.notekea.core.platform.data.PropertiesFileSettingsFactory
import app.notekea.core.platform.data.SqliteDatabaseFactory
import app.notekea.core.platform.domain.LinkOpener
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.SettingsHealth
import app.notekea.core.platform.domain.SystemAccent
import app.notekea.core.platform.domain.SystemAppearance
import app.notekea.core.platform.domain.SystemEnvironment
import app.notekea.core.platform.domain.SystemMotion
import app.notekea.core.ui.environment.AppEnvironment
import app.notekea.db.NotekeaDatabase
import com.russhwolf.settings.Settings
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

val jvmPlatformModule = module {
    single<AppDispatchers> { JvmAppDispatchers() }

    single<LocalCalendar> { JvmLocalCalendar() }

    single<CalendarLanguages> { JvmCalendarLanguages() }

    single {
        PropertiesFileSettingsFactory(appDataDirectory = get<PlatformConventions>().appDataDirectory)
    } bind SettingsHealth::class

    single<Settings> { get<PropertiesFileSettingsFactory>().create() }

    single<NotekeaDatabase> {
        SqliteDatabaseFactory(appDataDirectory = get<PlatformConventions>().appDataDirectory).create()
    }

    single<SystemEnvironment> { JvmSystemEnvironment() }

    single<LinkOpener> { DesktopLinkOpener(dispatchers = get()) }

    factoryOf(::AppEnvironment)

    single<SystemAccent> {
        CommandSystemAccent(operatingSystem = get<PlatformConventions>().operatingSystem, dispatchers = get())
    }

    single<SystemMotion> {
        CommandSystemMotion(operatingSystem = get<PlatformConventions>().operatingSystem, dispatchers = get())
    }

    single<SystemAppearance> {
        PortalSystemAppearance(operatingSystem = get<PlatformConventions>().operatingSystem, dispatchers = get())
    }
}
