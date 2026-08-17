import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.DetektCreateBaselineTask
import org.jlleitschuh.gradle.ktlint.KtlintExtension
import org.jlleitschuh.gradle.ktlint.tasks.KtLintCheckTask
import org.jlleitschuh.gradle.ktlint.tasks.KtLintFormatTask

plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.jetbrainsCompose) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinxSerialization) apply false
    alias(libs.plugins.detekt)
    alias(libs.plugins.ktlint)
}

// Resolved here so the `subprojects` block below doesn't touch the version catalog from
// inside another project's configuration.
val ktlintEngineVersion = libs.versions.ktlint.engine.get()
val ktlintComposeRules = libs.ktlint.compose.rules

subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    plugins.withId("org.jlleitschuh.gradle.ktlint") {
        // Compose-specific ktlint rules (naming, modifier order, state hoisting, …).
        dependencies {
            "ktlintRuleset"(ktlintComposeRules)
        }

        tasks.withType<KtLintCheckTask>().configureEach {
            exclude {
                it.file.invariantSeparatorsPath.contains("/build/generated/")
            }
        }

        tasks.withType<KtLintFormatTask>().configureEach {
            exclude {
                it.file.invariantSeparatorsPath.contains("/build/generated/")
            }
        }

        configure<KtlintExtension> {
            version = ktlintEngineVersion
            android = true
            verbose = true

            filter {
                exclude {
                    it.file.invariantSeparatorsPath.contains("/build/generated/")
                }
            }
        }
    }

    // `:detekt-rules` is skipped: it *provides* the ruleset below, so analyzing it would make
    // its own detekt task depend on its own jar. Every `plugins.withId` block therefore never
    // fires for it, and the module is left to ktlint alone.
    if (name != "detekt-rules") {
        apply(plugin = "io.gitlab.arturbosch.detekt")
    }
    plugins.withId("io.gitlab.arturbosch.detekt") {
        dependencies {
            "detektPlugins"(project(":detekt-rules"))
        }

        val isKmpModule = file("src/commonMain").exists()
        detekt {
            buildUponDefaultConfig = true
            allRules = false
            config.setFrom("$rootDir/detekt.yml")
        }

        tasks.withType<Detekt>().configureEach {
            exclude { it.file.invariantSeparatorsPath.contains("/build/generated/") }
            // Gradle's task-input validator inspects detekt's source roots
            // statically and flags an undeclared read from KSP output dirs.
            // Establish ordering even though the file-filter above excludes them.
            mustRunAfter(tasks.matching { it.name.startsWith("ksp") })
            if (isKmpModule && name != "detekt") {
                // KMP per-source-set tasks otherwise all share the extension's
                // default baseline file and clobber each other. Give each its own,
                // but only when the file actually exists (detekt fails if a configured
                // baseline file is missing).
                val sourceSet = name.removePrefix("detekt").replaceFirstChar { it.lowercase() }
                val baselineFile = file("$projectDir/detekt-baseline-$sourceSet.xml")
                if (baselineFile.exists()) {
                    baseline.set(baselineFile)
                }
            }
        }

        tasks.withType<DetektCreateBaselineTask>().configureEach {
            exclude { it.file.invariantSeparatorsPath.contains("/build/generated/") }
            mustRunAfter(tasks.matching { it.name.startsWith("ksp") })
            if (isKmpModule && name != "detektBaseline") {
                val sourceSet = name.removePrefix("detektBaseline").replaceFirstChar { it.lowercase() }
                baseline.set(file("$projectDir/detekt-baseline-$sourceSet.xml"))
            }
        }

        if (isKmpModule) {
            // KMP modules have per-source-set Detekt tasks (detektDesktopMain,
            // detektAndroidMain, etc.) but the plain `detekt` task is NO-SOURCE
            // because it expects src/main/kotlin. Aggregate so `:module:detekt`
            // actually covers the KMP source sets.
            afterEvaluate {
                tasks.named<Detekt>("detekt").configure {
                    // Each generated task only sees its own default source set, and no
                    // compilation claims commonTest — it would go unanalyzed otherwise.
                    val commonTest = file("src/commonTest/kotlin")
                    if (commonTest.exists()) {
                        setSource(files(commonTest))
                    }
                    dependsOn(
                        tasks.withType<Detekt>().matching { it.name != "detekt" },
                    )
                }
                tasks.named("detektBaseline").configure {
                    dependsOn(
                        tasks.withType<DetektCreateBaselineTask>().matching { it.name != "detektBaseline" },
                    )
                }
            }
        }
    }

    // KSP generates commonMain sources (Room, Ktorfit); ktlint filters them out, but the
    // task graph still has to know they are produced before the source tree is walked.
    afterEvaluate {
        val kspTaskName = "kspCommonMainKotlinMetadata"
        tasks.matching { it.name.startsWith("runKtlint") && it.name.contains("CommonMain") }
            .configureEach {
                val kspTask = tasks.findByName(kspTaskName)
                if (kspTask != null) {
                    dependsOn(kspTask)
                }
            }
    }
}
