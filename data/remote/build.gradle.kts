plugins {
    id("appollo41.kmp.library")
    alias(libs.plugins.ksp)
    alias(libs.plugins.ktorfit)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
            implementation(projects.core.networking)
            implementation(projects.domain)

            implementation(libs.ktorfit.lib)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)

            implementation(libs.napier)

            api(project.dependencies.platform(libs.koin.bom))
            api(libs.koin.core)
        }

        commonTest.dependencies {
            implementation(libs.ktor.client.mock)
        }
    }
}
