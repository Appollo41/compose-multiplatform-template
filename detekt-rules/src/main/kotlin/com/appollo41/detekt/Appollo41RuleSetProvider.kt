package com.appollo41.detekt

import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.RuleSet
import io.gitlab.arturbosch.detekt.api.RuleSetProvider

/**
 * Discovered by detekt through `META-INF/services`. The [ruleSetId] is the key these rules are
 * configured under in `detekt.yml`.
 */
class Appollo41RuleSetProvider : RuleSetProvider {

    override val ruleSetId: String = "Appollo41RuleSet"

    override fun instance(config: Config): RuleSet =
        RuleSet(
            id = ruleSetId,
            rules = listOf(
                RequireCustomResult(config),
                RequireCustomRunCatching(config),
            ),
        )
}
