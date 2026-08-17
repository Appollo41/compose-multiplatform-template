package com.appollo41.detekt

import io.gitlab.arturbosch.detekt.test.TestConfig
import io.gitlab.arturbosch.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RequireCustomRunCatchingTest {

    private val rule = RequireCustomRunCatching()

    @Test
    fun `flags runCatching in a file without the custom import`() {
        val findings = rule.lint(
            """
            package com.appollo41.app.users

            fun load() = runCatching { error("boom") }
            """.trimIndent(),
        )

        assertEquals(1, findings.size)
    }

    @Test
    fun `flags a receiver style runCatching call`() {
        val findings = rule.lint(
            """
            package com.appollo41.app.users

            fun load(text: String) = text.runCatching { length }
            """.trimIndent(),
        )

        assertEquals(1, findings.size)
    }

    @Test
    fun `allows runCatching once the custom one is imported`() {
        val findings = rule.lint(
            """
            package com.appollo41.app.users

            import com.appollo41.app.core.common.utils.runCatching

            fun load() = runCatching { error("boom") }
            """.trimIndent(),
        )

        assertTrue(findings.isEmpty(), "expected no findings, got: $findings")
    }

    @Test
    fun `flags a fully qualified kotlin runCatching call even with the custom import present`() {
        val findings = rule.lint(
            """
            package com.appollo41.app.users

            import com.appollo41.app.core.common.utils.runCatching

            fun load() = kotlin.runCatching { error("boom") }
            """.trimIndent(),
        )

        assertEquals(1, findings.size)
    }

    @Test
    fun `reports a fully qualified kotlin runCatching call once, not twice`() {
        val findings = rule.lint(
            """
            package com.appollo41.app.users

            fun load() = kotlin.runCatching { error("boom") }
            """.trimIndent(),
        )

        assertEquals(1, findings.size, "the qualified expression and its call must not both report")
    }

    @Test
    fun `ignores the package that declares the custom runCatching`() {
        val findings = rule.lint(
            """
            package com.appollo41.app.core.common.utils

            inline fun <R> runCatching(block: () -> R): Result<R> = TODO()
            """.trimIndent(),
        )

        assertTrue(findings.isEmpty(), "expected no findings, got: $findings")
    }

    @Test
    fun `honours a configured runCatching location`() {
        val configured = RequireCustomRunCatching(
            TestConfig("runCatchingFqName" to "net.example.core.runCatching"),
        )

        val findings = configured.lint(
            """
            package com.appollo41.app.users

            import net.example.core.runCatching

            fun load() = runCatching { error("boom") }
            """.trimIndent(),
        )

        assertTrue(findings.isEmpty(), "expected no findings, got: $findings")
    }

    @Test
    fun `leaves a differently named function alone`() {
        val findings = rule.lint(
            """
            package com.appollo41.app.users

            fun load() = runSafely { error("boom") }
            """.trimIndent(),
        )

        assertTrue(findings.isEmpty(), "expected no findings, got: $findings")
    }
}
