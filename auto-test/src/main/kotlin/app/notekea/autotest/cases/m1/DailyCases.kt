package app.notekea.autotest.cases.m1

import androidx.compose.ui.input.key.Key
import app.notekea.autotest.clickInTree
import app.notekea.autotest.openNote
import app.notekea.autotest.openVault
import app.notekea.autotest.titleField
import app.notekea.autotest.typeAtEnd
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ManualReason
import com.testbuddy.ShortcutModifier.Alt
import com.testbuddy.ShortcutModifier.Mod
import com.testbuddy.SuiteBuilder
import java.nio.file.Files
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val DAILY_VAULT = "Daily Vault"

fun SuiteBuilder.dailyCases() {
    todayButton()
    todayFromAnywhere()
    dayArrows()
    dailyFromSettings()
    dailyGaps()
    dailyInObsidian()
    todayInDoubt()
}

private fun SuiteBuilder.todayButton() {
    automated("1.10-01", "Today makes today's note once, in Journal") {
        openPlayground()

        val today = "$PLAYGROUND/Journal/${LocalDate.now()}.md"
        clickIcon("Today")
        expectFile(today)
        clickInTree(WELCOME)
        clickIcon("Today")
        expectText(LocalDate.now().toString())

        val journal = Files.list(file("$PLAYGROUND/Journal")).use { it.count() }

        if (journal != 4L) {
            throw CaseFailure(
                "expected one note for today in Journal, it holds $journal notes"
            )
        }
    }
}

private fun SuiteBuilder.todayFromAnywhere() {
    automated("1.10-02", "Mod+D opens today's note from the middle of typing") {
        openPlayground()
        clickInTree(WELCOME)
        typeAtEnd("This is a sample vault", " Sunny")
        press(Mod + Key.D)
        expectFile("$PLAYGROUND/Journal/${LocalDate.now()}.md")
        expectFile("$PLAYGROUND/Welcome.md", containing = "Sunny")
    }
}

private fun SuiteBuilder.dayArrows() {
    automated(
        "1.10-03",
        "The arrows and Mod+Alt+arrows step through the daily notes"
    ) {
        openPlayground()
        openNote("2026-10-21", "#travel")
        clickIcon("Previous daily note")
        expectText("Planted the last tomato seedlings", true)
        clickIcon("Next daily note")
        clickIcon("Next daily note")
        titleShows("2026-10-22")
        press(Mod + Alt + Key.DirectionLeft)
        titleShows("2026-10-21")
        press(Mod + Alt + Key.DirectionRight)
        titleShows("2026-10-22")
        openNote(WELCOME, WELCOME)
        expectNoText("Previous daily note")
    }
}

private fun SuiteBuilder.dailyFromSettings() {
    automated(
        "1.10-04",
        "Obsidian's daily note settings decide the folder, the name and the text"
    ) {
        openVault(DAILY_VAULT, "Diary")

        press(Mod + Key.D)
        val today = LocalDate.now()

        val note = "$DAILY_VAULT/Diary/${today.year}/${month(
            today
        )}/${dailyName(today)}.md"

        expectFile(note, containing = "# ${dailyName(today)}")

        expectFile(note, containing = "Created at ")

        expectFile(
            note,
            containing = "## Plan for ${today.format(
                DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)
            )}"
        )

        expectFile(note, containing = "- [ ]")
    }
}

private fun SuiteBuilder.dailyGaps() {
    automated("1.10-05", "Stepping back skips the days without a note") {
        openVault(DAILY_VAULT, "Diary")
        press(Mod + Key.D)
        expectText(dailyName(LocalDate.now()))
        press(Mod + Alt + Key.DirectionLeft)
        titleShows("Thursday, October 22nd 2026")
        press(Mod + Alt + Key.DirectionLeft)
        titleShows("Monday, October 19th 2026")
        openNote("Ideas", "Ideas")
        expectNoText("Previous daily note")
    }
}

private fun SuiteBuilder.dailyInObsidian() {
    manual("1.10-06", ManualReason.SYSTEM) {
        prepare(DAILY_VAULT)
        title("Obsidian encuentra la nota diaria que hizo Notekea")

        steps(
            "Si Obsidian no está instalado, pulsa Saltar este caso.\n1. Abre la Daily Vault " +
                "desde la carpeta Test data en Notekea y pulsa Ctrl+D (Cmd+D en macOS).\n2. Abre " +
                "la misma Daily Vault en Obsidian, activa el plugin principal Daily notes y " +
                "ejecuta \"Open today's daily note\"."
        )

        expected(
            "Obsidian abre la nota que hizo Notekea, con el mismo nombre y carpeta, en lugar " +
                "de crear otra."
        )
    }
}

private fun SuiteBuilder.todayInDoubt() {
    automated("1.10-07", "Today asks before it makes a note beside one that may be today's") {
        openPlayground()
        val today = "$PLAYGROUND/Journal/${LocalDate.now()}.md"
        Files.writeString(file("$PLAYGROUND/Journal/${LocalDate.now().toString().replace('-', ' ')}.md"), "Mine")
        press(Mod + Key.D)
        expectText("Create today’s note?")
        click("Cancel")
        expectNoText("Create today’s note?")
        expectNoFile(today)
        press(Mod + Key.D)
        click("Create note")
        expectFile(today)
    }
}

private fun CaseScope.titleShows(name: String) {
    titleField(name)
}

private fun month(date: LocalDate): String = date.format(
    DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH)
)

// Obsidian's "dddd, MMMM Do YYYY": Thursday, October 22nd 2026.
private fun dailyName(date: LocalDate): String {
    val day = date.dayOfMonth

    val suffix = when {
        day in 11..13 -> "th"
        day % 10 == 1 -> "st"
        day % 10 == 2 -> "nd"
        day % 10 == 3 -> "rd"
        else -> "th"
    }

    val weekday = date.format(DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH))

    return "$weekday, ${month(date)} $day$suffix ${date.year}"
}
