package app.notekea.ktlint.rules

import com.pinterest.ktlint.cli.ruleset.core.api.RuleSetProviderV3
import com.pinterest.ktlint.rule.engine.core.api.RuleProvider
import com.pinterest.ktlint.rule.engine.core.api.RuleSetId

class NotekeaRuleSetProvider : RuleSetProviderV3(RuleSetId(RULE_SET_ID)) {
    override fun getRuleProviders(): Set<RuleProvider> = setOf(
        RuleProvider { ExpressionOnAssignmentLineRule() },
        RuleProvider { ParameterOrderRule() }
    )

    companion object {
        internal const val RULE_SET_ID = "notekea"
        internal const val RULE_SET_MAINTAINER = "Notekea"
    }
}
