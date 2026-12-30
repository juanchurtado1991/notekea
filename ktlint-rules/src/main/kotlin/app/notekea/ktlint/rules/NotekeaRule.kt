package app.notekea.ktlint.rules

import app.notekea.ktlint.rules.NotekeaRuleSetProvider.Companion.RULE_SET_MAINTAINER
import com.pinterest.ktlint.rule.engine.core.api.AutocorrectDecision
import com.pinterest.ktlint.rule.engine.core.api.Rule
import com.pinterest.ktlint.rule.engine.core.api.RuleAutocorrectApproveHandler
import com.pinterest.ktlint.rule.engine.core.api.RuleId
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.EditorConfigProperty

typealias Emit = (
    offset: Int,
    errorMessage: String,
    canBeAutoCorrected: Boolean
) -> AutocorrectDecision

abstract class NotekeaRule(
    id: String,
    properties: Set<EditorConfigProperty<*>> = emptySet()
) : Rule(
        RuleId(id),
        About(RULE_SET_MAINTAINER),
        usesEditorConfigProperties = properties
    ),
    RuleAutocorrectApproveHandler
