# detekt-rules

Project-specific detekt rules, consumed by every other module as a `detektPlugins` dependency
(wired in the root `build.gradle.kts`). This module is the one subproject detekt is *not* applied
to — it provides the ruleset, so analyzing it would make its detekt task depend on its own jar.

| Rule | Enforces |
| --- | --- |
| `RequireCustomResult` | `com.appollo41.app.core.common.utils.Result` over `kotlin.Result` |
| `RequireCustomRunCatching` | the cancellation-safe `runCatching` over `kotlin.runCatching` |

Both are configured in the root `detekt.yml` under `Appollo41RuleSet`, and both accept an FqName
override so a fork that moves or renames the type only edits config:

```yaml
Appollo41RuleSet:
  active: true
  RequireCustomResult:
    active: true
    resultFqName: com.example.core.Result
  RequireCustomRunCatching:
    active: true
    runCatchingFqName: com.example.core.runCatching
```

## How the rules decide

Both checks are import-based rather than type-resolving, which lets them run on every source set
without a compiled classpath. The trade-off: a file that imports the custom symbol is trusted for
all of its unqualified references, so neither rule can catch a file that mixes both. A fully
qualified `kotlin.Result` / `kotlin.runCatching` is therefore reported regardless of imports, since
that is the only way the stdlib version can reach a file that already carries the custom import.

## Working on the rules

**Run `./gradlew --stop` after changing a rule.** The Gradle daemon caches detekt's rule
classloader by jar path, so a rebuilt jar at the same path can still be served from the previous
build's classes. A rule edit that appears to have no effect — stale finding messages, a fixed
duplicate that still duplicates — is almost always this and not the rule.

Unit tests use `detekt-test`'s `lint()` and are unaffected, since they load the classes directly:

```
./gradlew :detekt-rules:test
```

Because `lint()` bypasses the daemon's rule classloader, a green unit test is not by itself proof
the rule behaves that way in a real `detekt` run. Confirm end to end against a scratch file when
changing detection logic.
