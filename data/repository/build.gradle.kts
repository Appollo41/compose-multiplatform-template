plugins {
    id("appollo41.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
            implementation(projects.domain)
            implementation(projects.data.local)
            implementation(projects.data.remote)

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.napier)

            api(project.dependencies.platform(libs.koin.bom))
            api(libs.koin.core)
        }

        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.android)
        }

        // `data:local` exposes room-runtime with `api`, so the builder is already on the test
        // compile classpath; the bundled SQLite driver is not.
        getByName("desktopTest").dependencies {
            implementation(libs.sqlite.bundled)
        }
    }
}
