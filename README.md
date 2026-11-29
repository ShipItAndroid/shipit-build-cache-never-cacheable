# Build cache demo: the task that never hits the cache

A small Android app whose build has a custom Gradle task that generates
`build_info.properties` into the APK's assets. The app shows that file
on screen.

- **broken** flavor: `BuildInfoTask` (`buildSrc/.../BuildInfoTask.kt`)
- **fixed** flavor: `CacheableBuildInfoTask` (`buildSrc/.../CacheableBuildInfoTask.kt`)

Both tasks read the same input folder, `app/build-notes/`, and are wired in
with the AGP Variant API (`variant.sources.assets?.addGeneratedSourceDirectory`)
in `app/build.gradle.kts`.

## What breaks

`BuildInfoTask` has three separate problems:

1. **No `@CacheableTask`.** Custom task types are not cacheable by default,
   so Gradle never stores or loads this task's output. Every clean build
   runs it again.
2. **No `@PathSensitive` on `notesDir`.** A file input with no declared
   path sensitivity is fingerprinted as `ABSOLUTE`, so the cache key
   depends on where the project is checked out.
3. **A timestamp in the output (`built_at`).** The task writes different
   bytes every time it runs, so tasks that read its output
   (`compressBrokenDebugAssets`) miss the cache too.

Nothing fails and nothing warns. The build is just slower than it should be.

## The fix

`CacheableBuildInfoTask` adds `@CacheableTask`, declares
`@PathSensitive(PathSensitivity.RELATIVE)` on `notesDir`, and replaces the
timestamp with values that depend only on inputs (a content hash of the notes
and the version name).

There is also a halfway stage: `HalfwayBuildInfoTask` is the broken task with
only `@CacheableTask` added. On Gradle 9.9.1 that stage **fails the build**
with a "Missing normalization" validation error, because a cacheable task
must declare path sensitivity on its file inputs.

## Reproduce

Requirements: the Gradle wrapper in this repo (9.9.1), JDK 21, Android SDK 37.

Use an empty, throwaway local build cache so results are not affected by
anything already in your Gradle user home:

```sh
CACHE=/tmp/shipit-cache-1

# Fill the cache.
./gradlew --init-script scripts/isolated-cache.init.gradle.kts \
    -Pshipit.cacheDir=$CACHE --build-cache clean assembleBrokenDebug

# Clean rebuild from the warm cache.
./gradlew --init-script scripts/isolated-cache.init.gradle.kts \
    -Pshipit.cacheDir=$CACHE --build-cache --console=plain \
    clean assembleBrokenDebug
```

In the second run, look for `> Task :app:generateBrokenDebugBuildInfo` with no
`FROM-CACHE` label. Repeat with a new cache directory and `assembleFixedDebug`.
There, `generateFixedDebugBuildInfo` and `compressFixedDebugAssets` are both
`FROM-CACHE`.

### Ask Gradle why

```sh
./gradlew --build-cache --info -Dorg.gradle.caching.debug=true \
    :app:generateBrokenDebugBuildInfo --rerun-tasks
```

For the broken task this prints the `notesDir` fingerprint as
`ABSOLUTE_PATH{...}`, then:

```
Caching disabled for task ':app:generateBrokenDebugBuildInfo' because:
  Caching has not been enabled for the task
```

Run the same thing against `:app:generateFixedDebugBuildInfo` and the
fingerprint becomes `RELATIVE_PATH{...='01-cache.md' ...}`, followed by a
`Build cache key for task ...` line.

Note: these log lines contain the absolute path of your checkout. Film them
from a checkout path that reveals nothing personal.

### The halfway stage

```sh
./gradlew --build-cache -Pshipit.brokenStage=halfway clean assembleBrokenDebug
```

This fails with `Missing normalization ... property 'notesDir' is annotated
with @InputDirectory but missing a normalization strategy`.

### On the device

Install either APK. The broken app shows a `built_at` value that changes on
every clean build. The fixed app shows only input-derived values. The button
under the card lists the reasons for each flavor.

## Measurements

`measurements.json` has the method, raw values and medians from real runs on
one machine. The stable result is the task count on a clean rebuild from a
warm cache: broken runs 17 of 41 actionable tasks, fixed runs 15 of 41. The
wall times were taken while other builds ran on the same machine and are not
a meaningful speed comparison for a project this small.

`scripts/measure_cache.py <work-dir> [trials]` also measures a second
checkout at a different path (relocation). It has not been run yet.

## Sources

- Build cache, custom tasks not cacheable by default:
  https://docs.gradle.org/current/userguide/build_cache.html
- Relocatability and `ABSOLUTE` as the default path sensitivity, repeatable
  outputs: https://docs.gradle.org/current/userguide/build_cache_concepts.html
- `addGeneratedSourceDirectory`:
  https://developer.android.com/reference/tools/gradle-api/9.0/com/android/build/api/variant/SourceDirectories
- Variant API and `androidComponents`:
  https://developer.android.com/build/extend-agp
