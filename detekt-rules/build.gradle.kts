plugins {
    alias(libs.plugins.kotlinJvm)
}

kotlin {
    // A build-tool module: it never ships in the app, so it is free of the JVM 17 floor the
    // Android/desktop compilations hold to. It only has to load in the Gradle daemon's JVM.
    jvmToolchain(21)
}

dependencies {
    // `compileOnly`: detekt supplies its own API at analysis time, and bundling it into the
    // ruleset jar would put two copies of the API on detekt's classpath.
    compileOnly(libs.detekt.api)

    testImplementation(libs.detekt.test)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.junit)
}

tasks.withType<Test>().configureEach {
    useJUnit()
}
