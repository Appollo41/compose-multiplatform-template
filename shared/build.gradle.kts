plugins {
    id("appollo41.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // The only layer the UI is allowed to see.
            api(projects.domain)

            implementation(projects.core.common)
            implementation(projects.core.networking)
            implementation(projects.data.local)
            implementation(projects.data.remote)
            implementation(projects.data.repository)

            implementation(libs.kotlinx.coroutines.core)

            api(project.dependencies.platform(libs.koin.bom))
            api(libs.koin.core)
        }

        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.android)
        }
    }
}
