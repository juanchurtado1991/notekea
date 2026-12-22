package app.notekea.autotest.cases.m1

import app.notekea.autotest.openVault
import com.testbuddy.CaseScope

/** Opens the Playground Vault and waits for its Welcome note: where most cases start. */
internal fun CaseScope.openPlayground() = openVault(PLAYGROUND, WELCOME)

internal fun CaseScope.openPersonalNotes() = openVault(PERSONAL_NOTES, WELCOME)

internal fun CaseScope.openSample() = openVault(SAMPLE, HOME)
