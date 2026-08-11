plugins {
    id("appollo41.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // domain depends only on core:common
            implementation(projects.core.common)

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.napier)
        }

        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.android)
        }
    }
}
