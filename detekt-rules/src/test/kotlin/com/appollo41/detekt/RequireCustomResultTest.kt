package com.appollo41.detekt

import io.gitlab.arturbosch.detekt.test.TestConfig
import io.gitlab.arturbosch.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RequireCustomResultTest {

    private val rule = RequireCustomResult()

    @Test
    fun `flags a Result return type in a file without the custom import`() {
        val findings = rule.lint(
            """
            package com.appollo41.app.users

            fun load(): Result<String> = TODO()
            """.trimIndent(),
        )

        assertEquals(1, findings.size)
    }

    @Test
    fun `flags a Result parameter type in a file without the custom import`() {
        val findings = rule.lint(
            """
            package com.appollo41.app.users

            fun handle(result: Result<String>) = Unit
            """.trimIndent(),
        )

        assertEquals(1, findings.size)
    }

    @Test
    fun `allows Result once the custom Result is imported`() {
        val findings = rule.lint(
            """
            package com.appollo41.app.users

            import com.appollo41.app.core.common.utils.Result

            fun load(): Result<String> = TODO()
            """.trimIndent(),
        )

        assertTrue(findings.isEmpty(), "expected no findings, got: $findings")
    }

    @Test
    fun `flags Result success and Result failure factory calls`() {
        val findings = rule.lint(
            """
            package com.appollo41.app.users

            fun ok() = Result.success(1)

            fun boom() = Result.failure<Int>(IllegalStateException())
            """.trimIndent(),
        )

        assertEquals(2, findings.size)
    }

    @Test
    fun `flags a fully qualified kotlin Result reference even with the custom import present`() {
        val findings = rule.lint(
            """
            package com.appollo41.app.users

            import com.appollo41.app.core.common.utils.Result

            fun load(): kotlin.Result<String> = TODO()
            """.trimIndent(),
        )

        assertEquals(1, findings.size)
    }

    @Test
    fun `ignores the package that declares the custom Result`() {
        val findings = rule.lint(
            """
            package com.appollo41.app.core.common.utils

            sealed class Result<T> {
                internal data class Success<T>(val value: T) : Result<T>()
            }
            """.trimIndent(),
        )

        assertTrue(findings.isEmpty(), "expected no findings, got: $findings")
    }

    @Test
    fun `honours a configured Result location`() {
        val configured = RequireCustomResult(
            TestConfig("resultFqName" to "net.example.core.Result"),
        )

        val findings = configured.lint(
            """
            package com.appollo41.app.users

            import net.example.core.Result

            fun load(): Result<String> = TODO()
            """.trimIndent(),
        )

        assertTrue(findings.isEmpty(), "expected no findings, got: $findings")
    }

    @Test
    fun `leaves an unrelated type named differently alone`() {
        val findings = rule.lint(
            """
            package com.appollo41.app.users

            fun load(): QueryResult<String> = TODO()
            """.trimIndent(),
        )

        assertTrue(findings.isEmpty(), "expected no findings, got: $findings")
    }
}
