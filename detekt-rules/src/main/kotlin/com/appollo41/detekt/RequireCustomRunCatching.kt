package com.appollo41.detekt

import io.gitlab.arturbosch.detekt.api.CodeSmell
import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.Debt
import io.gitlab.arturbosch.detekt.api.Entity
import io.gitlab.arturbosch.detekt.api.Issue
import io.gitlab.arturbosch.detekt.api.Rule
import io.gitlab.arturbosch.detekt.api.Severity
import io.gitlab.arturbosch.detekt.api.config
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType

private const val DEFAULT_RUN_CATCHING_FQ_NAME = "com.appollo41.app.core.common.utils.runCatching"

/**
 * Reports uses of the stdlib `kotlin.runCatching`, which catches [kotlin.coroutines.cancellation.CancellationException]
 * along with everything else and so turns coroutine cancellation into an ordinary failure. The
 * project's own `runCatching` rethrows it.
 *
 * Import-based, with the same trade-off as [RequireCustomResult].
 */
class RequireCustomRunCatching(config: Config = Config.empty) : Rule(config) {

    /** Set `runCatchingFqName` in detekt.yml to point the rule at a fork's own `runCatching`. */
    private val runCatchingFqName: String by config(DEFAULT_RUN_CATCHING_FQ_NAME)

    private val runCatchingSimpleName: String get() = runCatchingFqName.substringAfterLast('.')
    private val runCatchingPackage: String get() = runCatchingFqName.substringBeforeLast('.')

    // Must not read the config above; see the note in [RequireCustomResult].
    override val issue = Issue(
        id = "RequireCustomRunCatching",
        severity = Severity.Defect,
        description = "Use the project's own cancellation-safe runCatching, not stdlib kotlin.runCatching.",
        debt = Debt.FIVE_MINS,
    )

    override fun visitKtFile(file: KtFile) {
        super.visitKtFile(file)
        if (file.packageFqName.asString() == runCatchingPackage) return

        // Before the import check, for the same reason as in RequireCustomResult.
        file.collectDescendantsOfType<KtDotQualifiedExpression> { expression ->
            expression.receiverExpression.text == "kotlin" &&
                expression.selectorExpression?.callee() == runCatchingSimpleName
        }.forEach { report(it) }

        if (file.hasCustomRunCatchingImport()) return

        file.collectDescendantsOfType<KtCallExpression> { call ->
            call.calleeExpression?.text == runCatchingSimpleName && !call.isKotlinQualified()
        }.forEach { report(it) }
    }

    /** True when this call is the selector of a `kotlin.` qualifier, which the pass above reported. */
    private fun KtCallExpression.isKotlinQualified(): Boolean {
        val qualified = parent as? KtDotQualifiedExpression ?: return false
        return qualified.selectorExpression == this && qualified.receiverExpression.text == "kotlin"
    }

    private fun KtExpression.callee(): String? = (this as? KtCallExpression)?.calleeExpression?.text

    private fun report(element: KtElement) =
        report(
            CodeSmell(
                issue = issue,
                entity = Entity.from(element),
                message = "Use $runCatchingFqName (cancellation-safe), not stdlib kotlin.runCatching " +
                    "which swallows CancellationException. Add `import $runCatchingFqName` to this file.",
            ),
        )

    private fun KtFile.hasCustomRunCatchingImport(): Boolean =
        importDirectives.any { it.importedFqName?.asString() == runCatchingFqName }
}
