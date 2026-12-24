package app.notekea.core.platform.di

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.data.JvmCalendarLanguages
import app.notekea.core.data.JvmLocalCalendar
import app.notekea.core.data.PropertiesFileSettingsFactory
import app.notekea.core.data.SqliteDatabaseFactory
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.time.CalendarLanguages
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.platform.data.CommandSystemAccent
import app.notekea.core.platform.data.CommandSystemMotion
import app.notekea.core.platform.data.DesktopLinkOpener
import app.notekea.core.platform.data.JvmSystemEnvironment
import app.notekea.core.platform.data.PortalSystemAppearance
import app.notekea.core.platform.domain.LinkOpener
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.SystemAccent
import app.notekea.core.platform.domain.SystemAppearance
import app.notekea.core.platform.domain.SystemEnvironment
import app.notekea.core.platform.domain.SystemMotion
import app.notekea.core.presentation.platform.AppEnvironment
import app.notekea.db.NotekeaDatabase
import com.russhwolf.settings.Settings
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

/**
 * Binds the desktop implementations of the platform ports (the system's dark theme too), the dispatchers, the app
 * settings file and database.
 */
val jvmPlatformModule = module {
    single<AppDispatchers> { JvmAppDispatchers() }

    single<LocalCalendar> { JvmLocalCalendar() }

    single<CalendarLanguages> { JvmCalendarLanguages() }

    single<Settings> {
        PropertiesFileSettingsFactory(
            appDataDirectory = get<PlatformConventions>().appDataDirectory
        ).create()
    }

    single<NotekeaDatabase> {
        SqliteDatabaseFactory(
            appDataDirectory = get<PlatformConventions>().appDataDirectory
        ).create()
    }

    single<SystemEnvironment> { JvmSystemEnvironment() }

    single<LinkOpener> { DesktopLinkOpener(dispatchers = get()) }

    factoryOf(::AppEnvironment)

    single<SystemAccent> {
        CommandSystemAccent(
            operatingSystem = get<PlatformConventions>().operatingSystem,
            dispatchers = get()
        )
    }

    single<SystemMotion> {
        CommandSystemMotion(
            operatingSystem = get<PlatformConventions>().operatingSystem,
            dispatchers = get()
        )
    }

    single<SystemAppearance> {
        PortalSystemAppearance(
            operatingSystem = get<PlatformConventions>().operatingSystem,
            dispatchers = get()
        )
    }
}
