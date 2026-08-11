import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.konan.target.HostManager

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.jetbrainsCompose)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlinxSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

kotlin {
    compilerOptions {
        optIn.add("kotlin.uuid.ExperimentalUuidApi")
    }

    // AGP 9 dropped `com.android.library` support for Kotlin Multiplatform, so the
    // Android target is declared here instead of in a top-level `android {}` block.
    android {
        // Must differ from the app module's namespace; AGP 9 enforces uniqueness.
        namespace = "com.appollo41.app.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    jvm("desktop")

    // iOS targets require the Apple toolchain (and KSP for native), which only exist on
    // macOS. Declare them on mac hosts only so Linux/Windows builds skip iOS.
    //
    // iosX64 (Intel Mac simulator) is intentionally absent: Compose Multiplatform 1.11
    // and androidx.lifecycle 2.11 stopped publishing iosX64 artifacts upstream.
    // Apple Silicon simulators use iosSimulatorArm64.
    if (HostManager.hostIsMac) {
        listOf(
            iosArm64(),
            iosSimulatorArm64()
        ).forEach { iosTarget ->
            iosTarget.binaries.framework {
                baseName = "ComposeApp"
                isStatic = true
            }
        }
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)

            // Room
            implementation(libs.room.runtime.android)
        }
        commonMain.dependencies {
            // Internal
            implementation(projects.core.common)

            // Compose
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
            implementation(libs.compose.foundation)
            implementation(libs.compose.animation)
            implementation(libs.compose.material3)
            implementation(libs.compose.material.icons.extended)
            implementation(libs.compose.material3.adaptive.navigation.suite)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.ui.tooling.preview)

            // App lifecycle
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.navigation)
            implementation(libs.androidx.lifecycle.runtime.compose)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.koin.compose.viewmodel.navigation)

            // Ktor & Serialization
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization.json)

            // DateTime
            implementation(libs.kotlinx.datetime)

            // Room
            implementation(libs.room.runtime)
            implementation(libs.sqlite.bundled)

            // Logging
            implementation(libs.napier)

            // Adaptive UI
            implementation(libs.adaptive.ui)
        }
        getByName("desktopMain").dependencies {
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.ktor.client.cio)
        }
        if (HostManager.hostIsMac) {
            iosMain.dependencies {
                implementation(libs.ktor.client.darwin)
            }
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.appollo41.app.resources"
    generateResClass = auto
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

// Applies to the Android and desktop JVM compilations; the KMP Android target no
// longer exposes a `compileOptions` block of its own.
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile>().configureEach {
    compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
}

dependencies {
    val kspConfigurations = buildList {
        add("kspAndroid")
        add("kspDesktop")
        // iOS KSP configurations only exist when the iOS targets are declared (macOS hosts).
        if (HostManager.hostIsMac) {
            add("kspIosSimulatorArm64")
            add("kspIosArm64")
        }
    }
    kspConfigurations.forEach { add(it, libs.room.compiler) }
}
