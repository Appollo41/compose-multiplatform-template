This is a Compose Multiplatform project template targeting Android, iOS and Desktop.

## Project Structure

```
app/android          Android entry point (Application, Activity, launcher resources)
app/desktop          Desktop JVM entry point and native distribution config
app/ios              iOS entry point (Xcode project, SwiftUI host)

composeApp           Compose Multiplatform UI: screens, ViewModels, navigation, theme

shared               Koin aggregation; the only module composeApp depends on
domain               Models and repository interfaces
data/local           Room database, entities, DAOs, platform database builders
data/remote          Ktorfit APIs and DTOs
data/repository      Repository implementations and mappers
core/common          Dispatchers and app-wide configuration
core/networking      Pooled Ktor client, default config, NetworkException

build-logic          The `appollo41.kmp.library` convention plugin
```

Each module has `src/commonMain` plus `src/androidMain`, `src/desktopMain`, and
`src/iosMain` for platform-specific code:

- `commonMain/kotlin` — common Kotlin (no JVM code or Java libraries)
- `commonMain/composeResources` — vector icons, strings, and other shared resources
- `iosMain` — iOS customization and Kotlin/Native interop
- `androidMain` — Android customization and the full Android SDK
- `desktopMain` — Desktop JVM and Java libraries

iOS targets are declared only on macOS hosts, so Linux and Windows builds skip them.
`/app/ios` is required even though the UI is shared, and is where any SwiftUI code goes.

## Project Architecture

Dependencies point strictly downward:

```
composeApp ──▶ shared ──api───▶ domain
                  ├──impl──▶ core:common
                  ├──impl──▶ core:networking
                  ├──impl──▶ data:local
                  ├──impl──▶ data:remote
                  └──impl──▶ data:repository
```

`shared` re-exports `domain` with `api` and keeps everything else `implementation`,
so the UI sees models and repository interfaces but never `AppDatabase`, `UsersApi`,
or `UserRepositoryImpl`. Swapping a data source means touching one module.

The bundled `users` feature demonstrates the full loop: the refresh button fetches
from a remote API, maps DTOs to Room entities, upserts them, and the database's
`Flow` pushes domain models back to the list screen.

The screen layer is MVI: a ViewModel exposes `state: StateFlow<UiState>`,
`setEvent(event: UiEvent)`, and optionally `effects: Flow<SideEffect>`.

New modules apply the `appollo41.kmp.library` convention plugin from `build-logic`,
which configures targets, the Android namespace (derived from the module path),
JVM 17, and `commonTest`. A module's own build file declares only its dependencies.

## Static Analysis

ktlint and detekt are applied to every module from the root build file.

```
./gradlew ktlintCheck    # formatting; ./gradlew ktlintFormat auto-fixes
./gradlew detekt         # static analysis
```

Both also run as part of `./gradlew check`, and on every pull request against `main`
via `.github/workflows/PR-workflow.yml`. Formatting rules live in `.editorconfig`
(ktlint, plus the [Compose ktlint rules](https://github.com/mrmans0n/compose-rules)),
detekt rule tuning lives in `detekt.yml`. Generated sources under `build/` are excluded.

KMP modules get one detekt task per compilation (`detektMetadataCommonMain`,
`detektAndroidMain`, …); `:module:detekt` aggregates them and additionally analyzes
`commonTest`, which no compilation task claims.

## Library Dependencies
* [Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform) for UI framework;
* [Room Multiplatform](https://developer.android.com/kotlin/multiplatform/room) for SQLite database storage;
* [Koin](https://github.com/InsertKoinIO/koin) for dependency injection;
* [Ktor Client](https://github.com/ktorio/ktor) for networking layer;
* [Ktorfit](https://github.com/Foso/Ktorfit) for declarative HTTP API interfaces;
* [KotlinX Serialization](https://github.com/Kotlin/kotlinx.serialization) for serialization;
* [KotlinX DateTime](https://github.com/Kotlin/kotlinx-datetime) for date/time;
* [Napier](https://github.com/AAkira/Napier) for logging;
* [Calf Adaptive UI](https://github.com/MohamedRejeb/Calf) for native adaptive UI and accessing platform specific API;

## Useful links
Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html).