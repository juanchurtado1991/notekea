package app.notekea.autotest.cases.m5

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import com.testbuddy.CaseScope

/** Waits until the switch [label] is off, which it shows once the choice is saved. */
internal fun CaseScope.expectSwitchOff(label: String) {
    expectSwitch(label, isOff(), "off")
}

/** Waits until the switch [label] is on, which it shows once the choice is saved. */
internal fun CaseScope.expectSwitchOn(label: String) {
    expectSwitch(label, isOn(), "on")
}

private fun CaseScope.expectSwitch(label: String, state: SemanticsMatcher, said: String) {
    step("Expect “$label” $said")

    // A relaunch before the choice is saved read the old one (macOS, busy).
    ui.waitUntilAtLeastOneExists(
        hasContentDescription(value = label) and state,
        waitMillis
    )
}
