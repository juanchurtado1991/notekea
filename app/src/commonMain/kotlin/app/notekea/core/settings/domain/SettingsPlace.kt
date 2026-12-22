package app.notekea.core.settings.domain

/**
 * Every setting a person can be shown, as an Android intent names a screen: its section ([topic]) and the [words]
 * people use for it, in English and Spanish. A new setting gets its place here and its spotlight on screen
 * (`GUIDELINES.md`, Settings), which `SettingsPlacesTest` checks.
 */
enum class SettingsPlace(
    val topic: SettingsTopic,
    val words: List<String>
) {
    CHAT_MEMORY_ON(
        SettingsTopic.CHAT_MEMORY,
        listOf("chat memory", "remember", "memory", "memoria", "recordar", "recuerda", "what the chat knows")
    ),
    CHAT_MEMORY_FORGET_ALL(
        SettingsTopic.CHAT_MEMORY,
        listOf("forget everything", "forget", "olvidar todo", "olvidar", "borrar la memoria", "clear memory")
    ),
    GENERAL_LANGUAGE(
        SettingsTopic.GENERAL,
        listOf("language", "idioma", "english", "inglés", "spanish", "español", "lenguaje")
    ),
    GENERAL_OPEN_LAST_VAULT(
        SettingsTopic.GENERAL,
        listOf("last vault", "at startup", "when it starts", "último vault", "al iniciar", "al abrir")
    ),
    GENERAL_SHOW_WELCOME(
        SettingsTopic.GENERAL,
        listOf("welcome", "onboarding", "bienvenida", "tutorial", "first run", "primeros pasos")
    ),
    EDITOR_TEXT_SIZE(
        SettingsTopic.EDITOR,
        listOf("text size", "font size", "bigger text", "smaller text", "tamaño de letra", "letra", "fuente")
    ),
    EDITOR_LINE_WIDTH(
        SettingsTopic.EDITOR,
        listOf("line width", "wide", "narrow", "ancho de línea", "ancho", "angosto", "columna")
    ),
    PROPERTIES_NEW_NOTE(
        SettingsTopic.PROPERTIES,
        listOf(
            "new note properties",
            "created date",
            "fecha de creación",
            "propiedades de cada nota",
            "due date"
        )
    ),
    PROPERTIES_STATUSES(
        SettingsTopic.PROPERTIES,
        listOf("statuses", "status", "estados", "estado", "add a status", "agregar estado")
    ),
    PROPERTIES_CUSTOM(
        SettingsTopic.PROPERTIES,
        listOf(
            "custom property",
            "custom properties",
            "propiedad personalizada",
            "propiedades personalizadas",
            "new property",
            "nueva propiedad"
        )
    ),
    FILES_ATTACHMENTS(
        SettingsTopic.FILES,
        listOf("attachments folder", "attachments", "adjuntos", "carpeta de adjuntos", "images folder")
    ),
    FILES_DAILY_FOLDER(
        SettingsTopic.FILES,
        listOf("daily notes folder", "daily notes", "notas diarias", "carpeta de notas diarias", "journal")
    ),
    FILES_DAILY_FORMAT(
        SettingsTopic.FILES,
        listOf("date format", "formato de fecha", "yyyy", "fecha de la nota")
    ),
    FILES_TEMPLATES(
        SettingsTopic.FILES,
        listOf("templates folder", "templates", "plantillas", "carpeta de plantillas")
    ),
    SHORTCUTS_LIST(
        SettingsTopic.SHORTCUTS,
        listOf("shortcuts", "keyboard shortcuts", "atajos", "atajos de teclado", "teclas")
    ),
    ABOUT_VERSION(
        SettingsTopic.ABOUT,
        listOf("version", "versión", "which version", "qué versión", "update", "actualizar")
    ),
    ABOUT_DIAGNOSTICS(
        SettingsTopic.ABOUT,
        listOf("diagnostics", "diagnóstico", "report a bug", "reportar un error", "logs", "registros")
    ),
    ABOUT_PRIVACY(
        SettingsTopic.ABOUT,
        listOf(
            "privacy",
            "privacidad",
            "my data",
            "mis datos",
            "telemetry",
            "telemetría",
            "licenses",
            "licencias"
        )
    ),
    APPEARANCE_MODE(
        SettingsTopic.APPEARANCE,
        listOf("mode", "dark mode", "light mode", "modo", "modo oscuro", "modo claro", "oscuro", "claro")
    ),
    APPEARANCE_REDUCE_MOTION(
        SettingsTopic.APPEARANCE,
        listOf("reduce motion", "motion", "animations", "animaciones", "movimiento", "reducir movimiento")
    ),
    APPEARANCE_SYSTEM_ACCENT(
        SettingsTopic.APPEARANCE,
        listOf(
            "accent color",
            "system accent",
            "highlight color",
            "color de acento",
            "color del sistema",
            "acento"
        )
    ),
    APPEARANCE_THEME(
        SettingsTopic.APPEARANCE,
        listOf("theme", "themes", "color theme", "colors", "tema", "temas", "colores")
    ),
    AI_MODEL_SIZE(
        SettingsTopic.AI_MODEL,
        listOf("download the model", "download", "recommended", "descargar", "descargo", "recomendado")
    ),
    AI_MODEL_OTHER_SIZES(
        SettingsTopic.AI_MODEL,
        listOf(
            "other sizes",
            "compact",
            "standard",
            "powerful",
            "otros tamaños",
            "compacto",
            "estándar",
            "potentes",
            "tamaños"
        )
    ),
    AI_MODEL_FOLDER(
        SettingsTopic.AI_MODEL,
        listOf("models folder", "where are the models", "carpeta de modelos", "dónde se guardan")
    ),
    SYNC_ADDRESS(
        SettingsTopic.SYNC,
        listOf("repository address", "address", "https address", "url", "dirección", "direccion")
    ),
    SYNC_TOKEN(
        SettingsTopic.SYNC,
        listOf("token", "access token", "personal access token", "contraseña", "password", "llave")
    ),
    SYNC_AUTO(
        SettingsTopic.SYNC,
        listOf("sync by itself", "automatically", "automatic sync", "automático", "automáticamente")
    ),
    SYNC_INTERVAL(
        SettingsTopic.SYNC,
        listOf("look for changes", "how often", "minutes", "cada cuánto", "minutos", "intervalo")
    ),
    SYNC_CONNECT(
        SettingsTopic.SYNC,
        listOf("connect", "sync now", "stop syncing", "conectar", "conecto", "sincronizar ahora")
    )
}
