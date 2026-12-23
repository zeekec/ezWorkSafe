# ezWorkSafe - AGENTS.md

## Project Overview
Android app (Native Kotlin, MVVM) that displays real-time status of WiFi, Bluetooth, Microphone access, and Camera
access for work safety/privacy monitoring.

**Getting started:**
- [README.md](README.md) — project overview, features, screenshots, quick start
- [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) — build commands, architecture, sensor monitoring, testing, widget docs

## Context7 Usage
Use Context7 MCP for ALL Android SDK/API lookups — permission APIs, system services (WifiManager, BluetoothAdapter,
AudioManager, CameraManager), Flow/LiveData patterns. Training data may be outdated.

**Steps:**
1. `resolve-library-id` with library name (e.g., "Android SDK")
2. Pick best match by name, description, snippet count, reputation
3. `query-docs` with library ID + full question
4. Retry with `researchMode: true` if unsatisfied

## Build Commands
| Command | Purpose |
|---------|---------|
| `./gradlew build` | Build project |
| `./gradlew lint` | Run lint checks |
| `./gradlew test` | Run unit tests |
| `./gradlew createDebugUnitTestCoverageReport` | Unit test coverage report (JaCoCo) |
| `./gradlew installDebug` | Install to device |
| `./gradlew connectedDebugAndroidTest` | Run E2E tests (device/emulator) |
| `python3 scripts/wrap-markdown.py` | Word-wrap all markdown docs to 120 characters |

### Build gotchas
- **`allWarningsAsErrors = true`** (`app/build.gradle.kts:166`) — Kotlin compilation fails on any warning. Fix warnings
  before committing.
- **WorkManager transitive dep override** (`app/build.gradle.kts:202`) — Glance pulls WorkManager 2.7.1, which lacks
  `WorkDatabase_Impl` at runtime. Pinned to 2.11.2 explicitly. Do not remove or downgrade.
- **Configuration cache** enabled (`gradle.properties:12`) — clear with `./gradlew --no-configuration-cache` if cache
  causes issues.
- **JaCoCo + Robolectric** (`app/build.gradle.kts:15-20`) — `isIncludeNoClassesLocation = true` with `jdk.internal.*`
  exclusion required for Robolectric sandbox. Do not remove.
- **`src/testShared/` wiring** (`app/build.gradle.kts:169-173`) — added to both unit and androidTest KotlinCompile tasks
  via `source(fileTree(...))`. Shared test doubles (e.g., `FakeSensorRepository`) are visible to both suites.
- **Codecov ignores** (`codecov.yml`) — `MainActivity`, `AppInfoDialog`, `EzWorkSafeApp`, the Glance widget
  composables, and the `WidgetPreviews` publishing glue are excluded from unit coverage. `WidgetPreviewPolicy.kt`
  stays covered; device-dependent behavior is covered by E2E.

## Emulator Commands
| Command | Purpose |
|---------|---------|
| `android emulator list` | List available AVDs |
| `just emulator-start` | Start default AVD (**Pixel_8_Pro_Android_17**, Android 17/API 37 — matches the physical Pixel 8 Pro) |
| `just emulator-start Pixel_8_Pro` | Start a different AVD by name |
| `android emulator start --cold Pixel_8_Pro_Android_17` | Cold boot (no snapshot) |
| `just emulator-stop` | Stop default AVD |

Newest target AVD is `Pixel_8_Pro_Android_17` (`system-images;android-37.0;google_apis_playstore_ps16k;x86_64`, 16 KB
pages, Play Store). `PermissionRefreshE2eTest` is skipped at runtime (its `pm revoke` would kill the instrumentation
process), so `connectedDebugAndroidTest` is green and Android 17 does not report the empty `name="null"` JUnit failure
that class-level `@Ignore` produced (issue #212).

> `main` branch has repository rulesets requiring all changes through PRs (no direct pushes).

**PR workflow:**
- **Before starting a new fix**, checkout `main` and pull latest: `git checkout main && git pull origin main`
- Use `Fixes #N` (not `Fixes Issue #N`) in the PR body to auto-close issues on merge
- GitHub does NOT recognize `Fixes Issue #N` — the word "Issue" breaks keyword detection
- The commit message does not matter for auto-close, only the PR body
- Verify docs are updated: search `docs/` for references to the old behavior — check `DEVELOPMENT.md`, `API.md`,
  `PLAN.md`, and any `docs/superpowers/` specs/plans
- **Before enabling auto-merge**, run E2E tests: `./gradlew connectedDebugAndroidTest` (requires emulator/device)
- Use `gh pr merge --auto --squash` to enable auto-merge once CI/CodeQL pass

**CI notes:**
- Workflow requires `permissions: contents: read` for GITHUB_TOKEN
- Both "Decode keystore" and "Create keystore.properties" steps guarded by `if: env.KEYSTORE_B64 != ''`
- Release builds fail on PRs from forks unless keystore secrets are available
- **Weekly E2E workflow** (`.github/workflows/e2e.yml`) — runs `connectedDebugAndroidTest` every Monday 12:00 UTC on a
  KVM-accelerated Android 16 and 17 (API 36/37) emulators in a matrix. Also triggerable manually via
  `workflow_dispatch`.
- **CodeQL code scanning** (`.github/workflows/codeql.yml`) — `java-kotlin` analysis with a manual `./gradlew
  assembleDebug test` build (avoids keystore-gated release tasks, so it runs on fork PRs too). `init` pins `tools:` to
  `codeql-bundle-v2.27.1` because the runner default (2.27.0) caps Kotlin at `< 2.4.20` while bundle v2.27.1 ships
  Java/Kotlin library 9.3.1 (supports Kotlin 2.4.2x). Drop the `tools` pin once the runner default catches up. Requires
  `security-events: write`.
- **Semgrep code scanning** (`.github/workflows/semgrep.yml`) — source-based SAST (tree-sitter parser, so no
  Kotlin-version lag). Runs `p/kotlin` + `p/java` + `p/owasp-top-ten` packs (~560 rules) in the pinned
  `semgrep/semgrep:` container; `p/android` does NOT exist (HTTP 404) — do not add it. Token-free: `semgrep scan`
  without `SEMGREP_APP_TOKEN`, `--metrics=off`, no `--error` (findings land in the Security → Code scanning tab as
  category `semgrep` alongside CodeQL without failing CI). Mandatory `if: github.actor != 'dependabot[bot]'`. Dependabot
  does not track the container image tag — bump the pin manually. Scan produces ~22 benign/known findings: 19
  `github-actions-mutable-action-tag` on workflow action `@vX` tags (kept mutable by design so Dependabot tracks them),
  2 `dependabot-missing-cooldown`, and 1 `java.android.security.exported_activity.exported_activity` on the
  `MainActivity` launcher export (`AndroidManifest.xml:37`). The alerts were **dismissed via the code-scanning API**
  with per-type reasons (`false positive` for the launcher export; `won't fix` for the rest), and the mutable-action-tag
  alerts were re-dismissed in 2026-12 after action-version drift. Dismissal does NOT suppress the rules, so new drift
  still surfaces as alerts and must be re-dismissed.
- **Dependency Review** (`.github/workflows/dependency-review.yml`) — `actions/dependency-review-action@v5`, gated on
  `main` PRs at `fail-on-severity: moderate` + `license-check: true` + `comment-summary-in-pr: always`. Consumes the
  dependency graph fed by the Automatic Dependency Submission (Gradle) check, so it blocks merges that *introduce* a
  vulnerable/GHSA'd or denied-license dependency before merge (Dependabot only alerts after code lands). Registered as a
  **required status check** (context `dependency-review`, the job name) in the ProtectBranches ruleset. Requires
  `pull-requests: write` for the in-PR summary comment.
- **Release** (`.github/workflows/release.yml`) — tag-driven: pushing `v*` (e.g. `git push origin v0.2.0`) runs lint +
  unit tests, builds the signed APK, and creates a GitHub Release with `--generate-notes` (needs `contents: write`). The
  APK's `versionName`/`versionCode` are stamped from the tag (`-PversionName`/`-PversionCode`, computed as
  `major*10000+minor*100+patch`), so releases always match their tag. Fails fast (exit 1, no release) if
  `KEYSTORE_B64`/`KEYSTORE_PROPERTIES_B64` secrets are absent, so an unsigned APK is never published. `--generate-notes`
  bases notes on merged PRs since the previous tag — the first tag after adopting this workflow gives full-history
  notes.
- **App version is git-derived** (`app/build.gradle.kts`) — the nearest `vX.Y.Z` tag is the single source of truth;
  there is no version in `gradle.properties` (that second source of truth is what drifted to `0.1.0` while v0.2.0 was
  released). `versionName` is the tag plus a SemVer `+N` commit count past it (`0.2.0+7`, omitted when `N == 0`);
  `versionCode` stays tag-derived only (`major*10000+minor*100+patch`) so it is monotonic and never changes meaning for
  a published tag. Any workflow that builds Gradle **must** use `actions/checkout` with `fetch-depth: 0` — the default
  depth of 1 fetches no tags and silently degrades to the `0.0.0`/code-`1` fallback. Tags must be exactly
  `vMAJOR.MINOR.PATCH` (no prerelease suffix), and `minor`/`patch` must be `< 100`, or the build fails deliberately.
  Gradle tracks the external `git` process as a config-cache input, so committing correctly invalidates the entry and
  the `+N` count updates with no extra flags — do **not** "fix" this with `--no-configuration-cache`. See
  [DEVELOPMENT.md](docs/DEVELOPMENT.md#app-version).

## Current SDK Versions & Tools
| Config | Value |
|--------|-------|
| `compileSdk` | 37.1 |
| `minSdk` | 26 |
| `targetSdk` | 36 |
| AGP | 9.5.3 |
| Gradle wrapper | 9.9.4 |

## Required Permissions
- `ACCESS_WIFI_STATE` — WiFi status
- `BLUETOOTH` / `BLUETOOTH_CONNECT` — Bluetooth status
- `RECORD_AUDIO` — Mic access monitoring (runtime permission)
- `CAMERA` — Camera access monitoring (runtime permission)
- `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` — Foreground monitoring service

## Architecture: MVVM
**Package Structure:**
```
app/src/main/java/com/ezworksafe/
├── data/
│   ├── repository/    # SensorRepository interface + SystemSensorRepository impl
│   └── model/         # SensorStatus sealed class, SensorType enum
├── ui/
│   ├── viewmodel/     # SensorViewModel (exposes StateFlow per sensor)
│   └── view/          # MainActivity + StatusDashboard + AppInfoDialog + EzWorkSafeTheme
├── service/           # MonitoringService (foreground, pushes widget updates)
├── widget/            # SensorWidget (Glance), SensorWidgetReceiver, WidgetState singleton
└── util/              # PermissionHelper
```

**Real-time Pattern:** `callbackFlow` wrapping system callbacks:
- WiFi: `WifiManager` + `BroadcastReceiver` (real-time via broadcasts)
- Bluetooth: `BluetoothAdapter` + `BroadcastReceiver` (real-time via broadcasts)
- Mic: AppOps check (snapshot-only, no callback)
- Camera: `CameraManager` + AppOps check (snapshot-only, no callback)

## Android Gotchas
- Mic/Camera need **runtime permission** requests, not just manifest
- **By design**: "Active" means permission granted + AppOps allows hardware use, not that hardware is currently in use.
  The status indicates whether the sensor *can be accessed*, matching the app's workplace safety monitoring purpose. See
  [DEVELOPMENT.md](docs/DEVELOPMENT.md#sensor-monitoring).
- Background monitoring uses a **foreground service** (`MonitoringService`, `foregroundServiceType="specialUse"`) — the
  service is started on app launch and runs persistently to push widget updates
- Camera/mic are snapshot-based (no system callbacks): `observeMicStatus()` and `observeCameraStatus()` take a single
  snapshot via `emitState()` on flow creation. A foreground polling loop re-queries only these snapshot sensors every 2s
  via `refreshSnapshotSensors()`; WiFi/Bluetooth stay broadcast-driven. When backgrounded, `WhileSubscribed(5_000)`
  stops collection. No `AvailabilityCallback` or `AudioRecordingCallback` is registered — they were removed to avoid
  spontaneous state changes.
- Some `BroadcastReceiver` actions restricted since Android 8+
- **Android 16 AppOps limitation**: `checkOpNoThrow()` returns `MODE_IGNORED` for background processes regardless of
  actual privacy toggle state. This is server-side enforced with no client-side workaround. Mic/Cam privacy toggle
  changes are NOT detectable from background — the widget's right section (Mic/Cam) shows stale state until the user
  opens the app.
- **Mic/Cam status semantics**: `MODE_IGNORED`, `MODE_ERRORED`, and a caught `SecurityException` are app-specific or
  indeterminate. `Blocked` is reserved for device-wide restrictions (radio off or a verified system block);
  indeterminate results are shown as `Unknown`.
- **Notification privacy**: the foreground notification uses `VISIBILITY_PRIVATE` by design. Sensor text is hidden on
  secure lock screens but remains visible on insecure lock screens, in previews, and to notification listeners.
- **Widget dual-path architecture**: Glance `AppWidget` provides initial render (via WorkManager, ~45s delay). Real-time
  updates use direct `RemoteViews` push from `MonitoringService.pushWidgetUpdate()`, bypassing Glance entirely. See
  `app/src/main/res/layout/widget_sensor_status.xml` for the RemoteViews layout.
- **Widget previews**: both widgets override `providePreview` with neutral `Unknown` statuses; `EzWorkSafeApp` publishes
  generated previews on Android 15+ for the home-screen category (rate-limited), and `widget_info_*` declares
  `previewLayout` for Android 12+.
  Android 11 and lower have no `previewImage` fallback.
- **Widget sections**: Left section (WiFi/BT) updates in real-time via system broadcasts. Right section
  (Mic/Cam+timestamp) only reflects state from the last foreground refresh. The divider visually separates the two.
- **Notification "Refresh" action**: The foreground notification includes a "Refresh" button that opens `MainActivity`.
  The activity's `ON_RESUME` handler calls `refreshSensorFlows()` → `repository.refresh()`, which increments
  `refreshTrigger` causing all sensor flows to re-emit via `flatMapLatest`. This brings Mic/Cam state up to date.
- **`WidgetState` singleton**: Shared mutable state between `MonitoringService` (writer, `Dispatchers.Main`) and
  `SensorWidget` (reader, Glance thread). Fields are `@Volatile` for visibility. `lastRefreshTime` is updated by
  `MonitoringService.observeSensors()` only when the combined status snapshot changes, immediately before the widget
  push; it is **not** updated by `pushWidgetUpdate()` itself.
- **Widget click handler — triple path**: Tapping a Glance widget to open the app requires covering all three rendering
  paths:
  1. Initial XML layout — `setOnClickPendingIntent` in `SensorWidgetReceiver.onUpdate()`
  2. RemoteViews push — `openAppIntent` param in `buildWidgetRemoteViews()`
  3. Glance Compose — `.clickable(actionStartActivity<MainActivity>())` in `SensorWidget.kt` Each path has an
     independent click action; the Glance `clickable` only covers the last.
- **Receiver classes are intentionally duplicated**: `SensorWidgetReceiver` and `CompactWidgetReceiver` have
  near-identical `onUpdate()` logic. Do not refactor them into a shared base class — they extend
  `GlanceAppWidgetReceiver` with different `glanceAppWidget` types and may diverge.

## Reviews & Audits
Record every code-review, security-audit, or TODO finding as a GitHub issue in this repository. Do **not** create or
update `docs/review.md`, `docs/security-audit.md`, or `docs/todo.md`; those files are retired.

- Search existing issues before filing to avoid duplicates.
- Use the repository's issue types (Bug, Task, Feature) and labels (`security`, `priority: ...`).
- Include the affected file/line, why the finding still applies, and acceptance criteria.
- Close the issue when the fix merges; do not reopen a markdown report.

## Plan Execution
Default: **subagent-driven-development** — fresh subagent per task with two-stage review (spec compliance → code
quality) after each. See implementation plans in `docs/superpowers/plans/`.

## Implementation Plan
See [docs/PLAN.md](docs/PLAN.md) for the full implementation breakdown.

## Dependabot Alerts
- Alerts page (GitHub auth required): `https://github.com/zeekec/ezWorkSafe/security/dependabot`
- Fetch alerts via API:
  ```
  gh api -H "Accept: application/vnd.github+json" \
    -H "X-GitHub-Api-Version: 2022-11-28" \
    /repos/zeekec/ezWorkSafe/dependabot/alerts --paginate
  ```
- Dismiss as build-only (transitive toolchain deps not shipped in APK):
  ```
  gh api -X PATCH /repos/zeekec/ezWorkSafe/dependabot/alerts/<id> \
    --field state=dismissed \
    --field dismissed_reason=tolerable_risk \
    --field dismissed_comment="Build-time transitive dependency, not shipped in the APK"
  ```

## Testing

### Test locations
| Directory | Purpose |
|-----------|---------|
| `src/test/` | Unit tests (Robolectric + Mockito + `runTest`) |
| `src/testShared/` | Shared test doubles (e.g., `FakeSensorRepository`) — consumed by both unit and instrumented tests |
| `src/androidTest/` | Instrumented/E2E tests (device/emulator), `./gradlew connectedDebugAndroidTest` |

### Test patterns by layer
| Layer | Pattern | Config |
|-------|---------|--------|
| **Repository** (`SystemSensorRepositoryFlowsTest` + `AppOpsBlockedTest` + `AppOpsBlockedApi27Test` + `AppOpsBlockedApi28Test`) | Robolectric + real system services via `shadowOf()` — sets WifiManager state, grants permissions, mocks AppOps | `@Config` per class: `[O_MR1]`, `[Q]`, `[P]` for API-level variation |
| **Repository** (`SensorRepositoryTest`) | Plain JUnit with `mock(Context)` — tests `isOpBlocked()` and `FakeSensorRepository` | No Robolectric |
| **ViewModel** | `FakeSensorRepository` injected via mock `EzWorkSafeApp` | No Robolectric |
| **Service** | `Robolectric.buildService(MonitoringService::class.java)` — notification contents only; flow observation tested via Repository tests | `@Config(application = EzWorkSafeApp::class)` |
| **Widget** | WidgetState labels/metadata (unit) + `UiAutomation` for E2E | — |
| **E2E** | Compose UI assertions + `dumpsys activity services` via `UiAutomation.executeShellCommand` | Requires emulator/device |

### Key gotchas
- **`WidgetState` is a singleton** — `WidgetStateTest` resets state in `@Before`. Any test interacting with it must do
  the same or risk flaking from cross-test pollution.
- **`FakeSensorRepository` lives in `src/testShared/`**, not `src/test/`. It is NOT visible to production code. Add
  shared test doubles there, not in `src/test/`.
- **`MonitoringServiceTest` tests notification/RemoteViews construction only** — the `observeSensors` combine flow is
  covered by `SystemSensorRepositoryFlowsTest`. Do not add service-level flow tests.
- **`isOpBlocked()` is a package-level function** in `SystemSensorRepository.kt`, not a method on the class. It is
  tested by `SensorRepositoryTest`.
