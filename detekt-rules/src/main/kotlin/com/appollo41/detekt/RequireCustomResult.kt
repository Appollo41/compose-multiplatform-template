package com.appollo41.detekt

import io.gitlab.arturbosch.detekt.api.CodeSmell
import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.Debt
import io.gitlab.arturbosch.detekt.api.Entity
import io.gitlab.arturbosch.detekt.api.Issue
import io.gitlab.arturbosch.detekt.api.Rule
import io.gitlab.arturbosch.detekt.api.Severity
import io.gitlab.arturbosch.detekt.api.config
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtUserType
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType

private const val DEFAULT_RESULT_FQ_NAME = "com.appollo41.app.core.common.utils.Result"

/**
 * Reports uses of the stdlib `kotlin.Result` in favour of the project's own `Result`.
 *
 * The check is deliberately import-based rather than type-resolving, which keeps it runnable on
 * every source set without a compiled classpath. The trade-off: a file that imports the custom
 * `Result` is trusted for *all* of its unqualified `Result` references, so the rule cannot catch a
 * file that mixes both. A fully qualified `kotlin.Result` is reported either way, since that is the
 * only way the stdlib type can slip into a file that already carries the custom import.
 */
class RequireCustomResult(config: Config = Config.empty) : Rule(config) {

    /** Set `resultFqName` in detekt.yml to point the rule at a fork's own `Result`. */
    private val resultFqName: String by config(DEFAULT_RESULT_FQ_NAME)

    private val resultSimpleName: String get() = resultFqName.substringAfterLast('.')
    private val resultPackage: String get() = resultFqName.substringBeforeLast('.')

    // Must not read the config above: resolving a `by config` property needs `ruleId`, which is
    // read back off this very Issue. The configured name goes into the finding message instead.
    override val issue = Issue(
        id = "RequireCustomResult",
        severity = Severity.Defect,
        description = "Use the project's own Result type, not stdlib kotlin.Result.",
        debt = Debt.FIVE_MINS,
    )

    override fun visitKtFile(file: KtFile) {
        super.visitKtFile(file)
        if (file.packageFqName.asString() == resultPackage) return

        // Runs before the import check: an explicit `kotlin.Result` is the one form that survives
        // the custom import being present, so it is always worth reporting.
        file.collectDescendantsOfType<KtUserType> { type ->
            type.referencedName == "Result" && type.qualifier?.text == "kotlin"
        }.forEach { report(it) }

        if (file.hasCustomResultImport()) return

        file.collectDescendantsOfType<KtUserType> { type ->
            type.referencedName == resultSimpleName && type.qualifier == null
        }.forEach { report(it) }

        file.collectDescendantsOfType<KtDotQualifiedExpression> { expression ->
            expression.receiverExpression.text == resultSimpleName &&
                expression.selectorExpression?.text?.isResultFactoryCall() == true
        }.forEach { report(it) }
    }

    private fun report(element: KtElement) =
        report(
            CodeSmell(
                issue = issue,
                entity = Entity.from(element),
                message = "Use $resultFqName, not stdlib kotlin.Result. " +
                    "Add `import $resultFqName` to this file.",
            ),
        )

    private fun String.isResultFactoryCall(): Boolean = startsWith("success") || startsWith("failure")

    private fun KtFile.hasCustomResultImport(): Boolean =
        importDirectives.any { it.importedFqName?.asString() == resultFqName }
}
