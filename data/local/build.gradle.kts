import org.jetbrains.kotlin.konan.target.HostManager

plugins {
    id("appollo41.kmp.library")
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
            implementation(projects.domain)

            // Room (multiplatform). `api` because AppDatabase is part of this module's surface.
            api(libs.room.runtime)
            implementation(libs.sqlite.bundled)

            implementation(libs.napier)

            api(project.dependencies.platform(libs.koin.bom))
            api(libs.koin.core)
        }

        androidMain.dependencies {
            api(libs.room.runtime.android)
        }
    }
}

room3 {
    schemaDirectory("$projectDir/schemas")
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
