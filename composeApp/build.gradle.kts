import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.konan.target.HostManager

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.jetbrainsCompose)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    compilerOptions {
        optIn.add("kotlin.uuid.ExperimentalUuidApi")
    }

    // AGP 9 dropped `com.android.library` support for Kotlin Multiplatform, so the
    // Android target is declared here instead of in a top-level `android {}` block.
    android {
        // Must differ from the app module's namespace; AGP 9 enforces uniqueness.
        namespace = "com.appollo41.app.ui"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        // Off by default on KMP library targets, which leaves `variant.sources.assets` null and
        // gives composeResources nowhere to land. See the workaround at the bottom of this file.
        androidResources {
            enable = true
        }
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
            iosSimulatorArm64(),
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
            implementation(libs.compose.ui.tooling)
        }
        commonMain.dependencies {
            // Internal
            implementation(projects.shared)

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

            // Logging
            implementation(libs.napier)

            // Adaptive UI
            implementation(libs.adaptive.ui)
        }
        getByName("desktopMain").dependencies {
            implementation(libs.kotlinx.coroutines.swing)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.appollo41.app.resources"
    generateResClass = auto
}

// Applies to the Android and desktop JVM compilations; the KMP Android target no
// longer exposes a `compileOptions` block of its own.
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile>().configureEach {
    compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
}

// ---------------------------------------------------------------------------------------------
// WORKAROUND — remove once Compose Multiplatform packages Android assets under AGP's KMP plugin.
//
// CMP wires composeResources into Android assets through the legacy `com.android.library` plugin
// only. Under AGP 9's `com.android.kotlin.multiplatform.library` that path never runs: CMP's own
// `copyAndroidMainComposeResourcesToAndroidAssets` is created but its `outputDirectory` is never
// configured and nothing consumes it, so the APK ships zero composeResources and the first
// `painterResource`/`stringResource` call throws MissingResourceException at runtime. Desktop is
// unaffected — its equivalent task IS wired in. Still reproducible on 1.12.0-rc01.
//
// CMP's task type is `internal`, so it cannot be referenced here. This reproduces what it would
// have done: lay the prepared resources out as `composeResources/<packageOfResClass>/…` — the
// exact path the runtime resolver looks up — and register that as a generated assets directory.
// ---------------------------------------------------------------------------------------------
abstract class AssembleAndroidComposeResources : DefaultTask() {

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val preparedResources: ConfigurableFileCollection

    @get:Input
    abstract val resourcePackage: Property<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @get:Inject
    abstract val fs: FileSystemOperations

    @TaskAction
    fun assemble() {
        val root = outputDirectory.get().asFile
        fs.delete { delete(root) }
        fs.copy {
            from(preparedResources)
            into(File(root, "composeResources/${resourcePackage.get()}"))
        }
    }
}

val assembleAndroidComposeResources by tasks.registering(AssembleAndroidComposeResources::class) {
    // The prepare tasks emit into plain directories rather than declared outputs, so the
    // dependency has to be explicit.
    dependsOn(
        "prepareComposeResourcesTaskForCommonMain",
        "prepareComposeResourcesTaskForAndroidMain",
    )
    val generator = layout.buildDirectory.dir("generated/compose/resourceGenerator/preparedResources")
    preparedResources.from(
        generator.map { it.dir("commonMain/composeResources") },
        generator.map { it.dir("androidMain/composeResources") },
    )
    resourcePackage.set("com.appollo41.app.resources")
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(
            assembleAndroidComposeResources,
            AssembleAndroidComposeResources::outputDirectory,
        )
    }
}
