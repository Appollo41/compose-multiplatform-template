import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile
import org.jetbrains.kotlin.konan.target.HostManager

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val libs = the<VersionCatalogsExtension>().named("libs")

/** `:data:local` becomes `com.appollo41.app.data.local`. */
val modulePackage: String = "com.appollo41.app" +
    path.split(":").filter { it.isNotEmpty() }.joinToString(separator = "") { ".$it" }

extensions.configure<KotlinMultiplatformExtension> {
    compilerOptions {
        optIn.add("kotlin.uuid.ExperimentalUuidApi")
    }

    // AGP registers its KMP DSL as an `android` extension on the Kotlin extension. Resolving it
    // by name and type avoids depending on generated accessors inside a precompiled script plugin.
    (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryExtension>("android") {
        namespace = modulePackage
        compileSdk = libs.findVersion("android-compileSdk").get().requiredVersion.toInt()
        minSdk = libs.findVersion("android-minSdk").get().requiredVersion.toInt()

        // Run commonTest on the Android target as host (unit) tests.
        withHostTest {}
    }

    jvm("desktop")

    // iOS targets require the Apple toolchain, which only exists on macOS. Declare them on mac
    // hosts only so Linux/Windows builds skip iOS entirely.
    if (HostManager.hostIsMac) {
        iosArm64()
        iosSimulatorArm64()
    }

    sourceSets.named("commonTest") {
        dependencies {
            implementation(libs.findLibrary("kotlin-test").get())
            implementation(libs.findLibrary("kotlinx-coroutines-test").get())
        }
    }
}

// Applies to the Android and desktop JVM compilations.
tasks.withType<KotlinJvmCompile>().configureEach {
    compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
}

// AGP's host-test lint tasks read KSP's generated source directories but do not declare the
// dependency, which Gradle 9 rejects as a validation error. Wire it explicitly in modules that
// run KSP (`:data:local` for Room, `:data:remote` for Ktorfit).
plugins.withId("com.google.devtools.ksp") {
    tasks.matching {
        it.name.contains("AndroidHostTest") && (it.name.startsWith("lint") || it.name.contains("LintModel"))
    }.configureEach {
        dependsOn(tasks.matching { it.name == "kspAndroidHostTest" })
    }
}
