package app.notekea.autotest.cases.m5

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import com.testbuddy.CaseScope

// A switch shows its new state once the choice is saved: a relaunch before that read the old one (macOS, busy).
private const val SAVED_MILLIS = 10_000L

/** Waits until the switch [label] is off, which it shows once the choice is saved. */
internal fun CaseScope.expectSwitchOff(label: String) {
    expectSwitch(label = label, state = isOff(), said = "off")
}

/** Waits until the switch [label] is on, which it shows once the choice is saved. */
internal fun CaseScope.expectSwitchOn(label: String) {
    expectSwitch(label = label, state = isOn(), said = "on")
}

private fun CaseScope.expectSwitch(label: String, state: SemanticsMatcher, said: String) {
    step(description = "Expect “$label” $said")

    ui.waitUntilAtLeastOneExists(
        matcher = hasContentDescription(value = label) and state,
        timeoutMillis = SAVED_MILLIS
    )
}
