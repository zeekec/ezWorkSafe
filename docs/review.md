# Code & Documentation Review

**Date:** 2026-05-25 **Last updated:** 2026-09-22 (session 8 — re-review of dependency bump + existing findings)
**Commit:** HEAD of `main` **Review scope:** Full codebase, tests, config, docs, CI, security

---

## Architecture

MVVM with clear separation of concerns. Interface-based `SensorRepository` + `SystemSensorRepository` implementation.
`callbackFlow` + `flatMapLatest` pattern for reactive sensor observations is idiomatic Kotlin coroutines.

The `WidgetState` singleton is a pragmatic choice for cross-component state sharing between the service and Glance
widgets. The `lastRefreshTime` is set by `MonitoringService.observeSensors()` alongside the `WidgetState.statuses`
write, keeping the data layer free of widget dependencies.

---

## Strengths

### Code quality
- Clean MVVM with interface-based repository pattern
- Well-chosen `callbackFlow` + `flatMapLatest` for reactive sensor observations
- `FakeSensorRepository` enables deterministic E2E and unit tests
- `FormatUtils.formatLastUpdated()` extracted as pure-Kotlin function — testable without Android mocking
- `isOpBlocked()` extracted as pure function
- `buildWidgetRemoteViews()` extracted as top-level testable function
- Permission helper is version-aware (`BLUETOOTH_CONNECT` on API 31+)
- ProGuard strips `Log.d` and `Log.w` via `-assumenosideeffects`
- `WidgetColors.kt` centralizes widget colors (eliminates duplication)
- `STOP_TIMEOUT_MILLIS` named constant replaces magic number `5_000`
- No dead imports, no unused resources
- `FakeSensorRepository` consolidated in `testShared` source set (PR #60)
- Configuration cache: `./gradlew build` in < 1s on cache hit
- `SensorStatus.Blocked` state distinguishes hardware-off from denied
- `AppInfoDialog` uses `PackageManager.PackageInfoFlags` on API 33+ (API.md N-2 resolved)
- Previous review issues fixed: `CellIds` dead code removed, `@OptIn(ExperimentalCoroutinesApi)` retained where needed,
  `isWifiEnabled` replaced with `getWifiState()`, widget colors extracted to `WidgetColors.kt`,
  `5_000` extracted to `STOP_TIMEOUT_MILLIS`, layer violation moved to service, unused import removed

### UI
- Edge-to-edge display with `safeDrawingPadding()`
- Dark/light mode via Material You dynamic colors (API 31+) and seeded fallback
- About & Help sheet with expandable sections, documents widget Mic/Cam limitation
- Custom widget initial layout replaces 45s Glance blank loading state
- Triple-path widget click handler (initial XML, RemoteViews push, Glance Compose)
- Widget vertical centering fix applied (FrameLayout overlay approach)
- AppInfoDialog with expandable sections for About, How It Works, Permissions

### Testing
- Unit tests: 57 tests across ViewModel, Repository (System + Fake), SensorStatus, WidgetState, FormatUtils, PermissionHelper, MonitoringService, widget receivers, Robolectric flow integration
- E2E tests: 32 tests across dashboard (sensor states), widget metadata, notification via `dumpsys`, theme, compact widget, quick settings toggle — 1 @Ignored
- `FakeSensorRepository` shared between unit and E2E tests via `testShared` source set
- `SystemSensorRepositoryFlowsTest.kt` uses Robolectric for real system-service integration
- `SensorRepositoryTest.kt` tests `isOpBlocked()` pure function exhaustively (3 test methods)
- E2E notification verification via `dumpsys activity services`

### Security & compliance
- `allowBackup="false"`, `fullBackupContent="false"`
- Pre-commit hook blocks `keystore.properties` commits
- `afterEvaluate` warning when keystore missing
- Dependabot alerts dismissed as build-only transitive deps
- Apache 2.0 license with SPDX headers on all Kotlin files
- All runtime deps Apache 2.0; test-only deps MIT/EPL/BSD
- No network calls, no persistent storage — minimal attack surface

### Documentation
- AGENTS.md: comprehensive build/test commands, architecture, gotchas, Dependabot, emulator commands
- PLAN.md: full implementation plan with post-plan additions
- API.md: detailed API reference with docs links
- review.md: this file
- security-audit.md: security audit
- widget_spacing.md: detailed widget centering analysis

---

## Issues Found

### Low (previously identified, still open)

**18. Redundant SDK guard in `isOpBlocked()`** **Status: ✓ FIXED.**
- File: `SystemSensorRepository.kt:266-267`
- `isOpBlocked(sdk, opResult)` checked `sdk >= Build.VERSION_CODES.P`, but the only production caller `isAppOpBlocked()` already returns `false` for SDK < P. The SDK check was redundant for all in-app call paths.
- **Fix:** Removed the `sdk: Int` parameter and the SDK comparison. `isOpBlocked(opResult)` now simply checks `opResult == AppOpsManager.MODE_IGNORED`.

**19. `SensorStatus.Inactive` never emitted by any flow** **Status: ✓ FIXED.**
- File: `SensorStatus.kt:27`
- `Inactive` was defined as a valid status but never produced by any sensor flow. It appeared only as a default placeholder in `WidgetState.kt:21` and `FakeSensorRepository.kt:14`.
- **Fix:** Removed the `Inactive` variant entirely. All placeholders now use `Unavailable`, consistent with `SensorViewModel`'s initial state convention.

**20. Redundant Glance modifier chaining**
- File: `SensorWidget.kt:84-86, 94-96, 118-120`
- `.width(1.dp)` followed by `.size(1.dp, 30.dp)` — the `.width()` is overridden by `.size()`. Same pattern at lines 94-96 and 118-120.
- **Fix:** Remove the redundant `.width()` calls.

**21. Unsafe cast in MonitoringService** **Status: ✓ FIXED.**
- File: `MonitoringService.kt:82`
- `(application as EzWorkSafeApp)` will throw `ClassCastException` if the Application is not `EzWorkSafeApp`. Works in production (manifest guarantees it) but fragile in Robolectric tests with custom Application classes.
- **Fix:** Use `(application as? EzWorkSafeApp)?.sensorRepository` with a fallback.

**22. WidgetState singleton has no encapsulation**
- File: `WidgetState.kt:18-25`
- `object WidgetState` exposes public `@Volatile var` fields. Nothing prevents third-party code from writing to `WidgetState.statuses` from any thread.
- **Fix:** Make fields `internal` or wrap in `AtomicReference` / `StateFlow`.

**23. Duplicate receiver click-handler code**
- Files: `SensorWidgetReceiver.kt:30-41`, `CompactWidgetReceiver.kt:30-41`
- Both receivers have identical `onUpdate` logic differing only in the layout resource used. AGENTS.md explicitly documents this as intentional non-refactoring.
- **Status:** By design per AGENTS.md.

**24. PFD leak in notification E2E** **Status: ✓ FIXED.**
- File: `MonitoringServiceNotificationE2eTest.kt:39-45`
- `ParcelFileDescriptor` may leak if `FileInputStream` constructor throws before `pfd.close()` is reached.
- **Fix:** Wrap the entire block in `pfd.use { pfd -> ... }`.

**25. Ambiguous matchers in StatusDashboardE2eTest** **Status: ✓ FIXED.**
- File: `StatusDashboardE2eTest.kt:88,101`
- `onNodeWithText("Active")` matches ANY composable with text "Active". If two sensors show "Active" simultaneously, this crashes with `AmbiguousViewMatcherException`.
- **Fix:** Use `hasAnySibling(hasText("SensorName"))` for disambiguation, as done in the mic/cam tests.

**26. WidgetState singleton not reset between E2E classes** **Status: ✓ FIXED.**
- File: `SensorWidgetE2eTest.kt`
- No `@Before` reset of `WidgetState`. Since E2E tests share a process, `WidgetState` state leaks across test classes.
- **Fix:** Add `@Before` reset (or use `@BeforeClass` teardown).

**27. Tautological refresh-reemission test** **Status: ✓ FIXED.**
- File: `SensorRepositoryTest.kt:63-71`
- `refresh triggers flow re-emission` uses a null-service mock context, so both `first` and `afterRefresh` return `Unavailable`. The test name claims re-emission is verified, but the assertion is tautological.
- **Fix:** Use `SystemSensorRepositoryFlowsTest.kt:148-159` (which actually changes state) instead; remove the tautological test.

**28. Widget rendering test misleading** **Status: ✓ FIXED.**
- File: `SensorWidgetE2eTest.kt:68-80`
- Test named `widgetState_can_be_updated_and_widget_renders` only checks `WidgetState.statuses` label strings. No RemoteViews layout inflation or rendering verification occurs.
- **Fix:** Rename test to match what it actually tests, or add RemoteViews inflation assertions.

**29. buildWidgetRemoteViews assertions are shallow** **Status: ✓ FIXED.**
- File: `MonitoringServiceTest.kt:33-99`
- Four tests only assert `assertNotNull(views)` on buildWidgetRemoteViews output. No RemoteViews content (text values, colors, click handlers) is verified.
- **Fix:** Added `views.layoutId` and reflective action-count assertions via `getActionCount()` (ShadowRemoteViews unavailable in Robolectric 4.16.1). Layout inflation not supported by this Robolectric version.

### New This Session (2026-05-25)

#### Medium

**30. Unused `context` parameter in `WidgetContent` composable**
- File: `SensorWidget.kt:57`
- The `context: Context` parameter is passed from `provideGlance` (line 51) but never referenced in the function body. Dead code that increases cognitive load.
- **Fix:** Remove the `context` parameter from `WidgetContent()` and the `context = context` argument at the call site. If context is needed later, use `LocalContext.current`.
- **Status: Fixed in PR #118.**

**31. 2-second polling loop in MainActivity**
- File: `MainActivity.kt:64-71`
- The `while(true)` loop calls `viewModel.refresh()` every 2 seconds while in `Lifecycle.State.STARTED`.
- **Status: By design** — This is the only mechanism to detect Android 16 Mic/Cam privacy toggle changes in real-time while the app is foregrounded. Battery impact is negligible (~60-120ms CPU/min foreground). The polling only runs while the app is visible and stops immediately when backgrounded via `repeatOnLifecycle(STARTED)`.

**32. Unused `audioManager` variable in `observeMicStatus()`**
- File: `SystemSensorRepository.kt:203` **Status: ✓ FIXED.**
- The `audioManager` variable was assigned via `context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager`, null-checked, but never referenced again after the null-check block. The service lookup was only used as a null-probe.
- **Fix:** Removed both the `audioManager` variable and the null-check block. Permission + AppOps check is sufficient — `AudioManager` is guaranteed available on all Android devices. Unused import also removed.
- **Status: ✓ FIXED.**

#### Low

**33. Inconsistent flow termination in Mic/Cam callbackFlows**
- Files: `SystemSensorRepository.kt:206, 241`
- Error paths in `observeMicStatus()` and `observeCameraStatus()` use explicit `close()` calls, while normal paths use `awaitClose { }`. The `close()` calls skip the cleanup callback.
- **Fix:** Replace `close()` with `awaitClose { }` for consistency.

**34. `for` loop with `continue` in `BuildWidgetRemoteViews`**
- File: `BuildWidgetRemoteViews.kt:44`
- Uses traditional `for` loop with `continue` statement instead of idiomatic Kotlin `.forEach {}`. Functional style is used throughout the rest of the codebase.
- **Fix:** Replace with `statuses.forEach { (type, status) -> ... }` using `return@forEach` for skip.

**35. Unused import in MonitoringServiceNotificationE2eTest** **Status: ✓ FIXED.**
- File: `MonitoringServiceNotificationE2eTest.kt:7`
- `import android.os.ParcelFileDescriptor` is unused — the type is inferred from the return type of `executeShellCommand()`.
- **Fix:** Removed the unused import.

**36. Indentation inconsistency in Glance modifier chain**
- File: `SensorWidget.kt:121`
- `.background(ColorProvider(widgetBorderColor))` indented at the same level as the `Box` composable start rather than under the `.size()` call like its counterpart at lines 85-87.
- **Fix:** Add 4 more spaces of indentation to `.background(...)`.

**37. All user-facing strings hardcoded**
- File: `AppInfoDialog.kt:67-203`
- All UI strings are Kotlin string literals rather than `strings.xml` resources. Prevents localization.
- **Fix:** Extract user-facing strings to `res/values/strings.xml`.

**38. Room ProGuard rule is dead code**
- File: `proguard-rules.pro:9-11`
- `-keep class * extends androidx.room.RoomDatabase { <init>(); }` keeps RoomDatabase constructors, but Room is not a dependency in build.gradle.kts. Dead configuration.
- **Status: ✓ FIXED** (PR #104) — Lines removed by commit `2a1b10a`.

**39. `@OptIn(ExperimentalCoroutinesApi)` annotation unnecessary**
- File: `SystemSensorRepository.kt:50`
- `flatMapLatest` has been stable since kotlinx-coroutines 1.6.0. The annotation is visual noise.
- **Fix:** Remove the `@OptIn` annotation and the `ExperimentalCoroutinesApi` import.

### New Test Quality Issues

**40. SensorViewModelTest missing behavioral coverage** **Status: ✓ FIXED.**
- File: `SensorViewModelTest.kt`
- Only tests initial state values and `sensorTypes`. Does not test that `refresh()` propagates to the repository or that state flows change when `FakeSensorRepository` emits new values.
- **Fix:** Added `refresh calls repository refresh` (Mockito verify) and `status flow updates when repository emits` (FakeSensorRepository + StateFlow collector). Requires `Dispatchers.setMain` + `runTest`.

**41. Widget receiver tests only verify non-null RemoteViews** **Status: ✓ FIXED.**
- Files: `SensorWidgetReceiverTest.kt`, `CompactWidgetReceiverTest.kt`
- Both test classes only verify `updateAppWidget` was called with non-null RemoteViews. No layout resource, click PendingIntent, or view property checks.
- **Fix:** Added `views.layoutId` assertions (`widget_initial_layout` / `widget_compact_initial`). ShadowRemoteViews unavailable in Robolectric 4.16.1 so click handler verification was not added.

**42. `lastRefreshTime` test is tautological** **Status: ✓ FIXED.**
- File: `WidgetStateTest.kt:50-54`
- Sets `WidgetState.lastRefreshTime = time` then asserts `> 0` instead of asserting equality with `time`.
- **Fix:** Replace `assertTrue(WidgetState.lastRefreshTime > 0)` with `assertEquals(time, WidgetState.lastRefreshTime)`.

**43. `areRuntimePermissionsGranted()` never tested** **Status: ✓ FIXED.**
- File: `PermissionHelperTest.kt`
- Tests validate `getRequiredRuntimePermissions()` but never test `areRuntimePermissionsGranted()`, which has real Android permission-checking behavior.
- **Fix:** Added Robolectric-based tests with `shadowOf().grantPermissions()` for all-granted and deny scenarios.

### Info

| # | Finding | File | Description |
|---|---------|------|-------------|
| 1 | Fixed color scheme uses Material3 defaults for non-primary | `EzWorkSafeTheme.kt:31` | Only `primary` is overridden; all other slots use Material3 defaults. Intentional for simple app. |
| 2 | `afterEvaluate` incompatible with configuration cache | `app/build.gradle.kts:143` | **✓ FIXED (PR #104)** — replaced with top-level `if` block, compatible with config cache. |
| 3 | Duplicate JaCoCo version config | `app/build.gradle.kts:10,76` | **✓ FIXED (PR #104)** — `testCoverage { jacocoVersion }` removed. |
| 4 | Missing explicit `kotlin("android")` plugin | `app/build.gradle.kts:4` | **Resolved by AGP 9** — the Android Gradle plugin embeds Kotlin; no base KGP plugin needed. |
| 5 | Missing `dataExtractionRules` in manifest | `AndroidManifest.xml:26-27` | **✓ FIXED (PR #104)** — `android:dataExtractionRules="@xml/data_extraction_rules"` added. |

### Documentation Accuracy Issues — All Resolved

| # | Doc | What it said | What it now says | Status |
|---|-----|-------------|-----------------|--------|
| 1 | `API.md:243` | Kotlin Compose plugin `2.2.10` | `2.3.21` | ✓ FIXED |
| 2 | `API.md:268` | `mockito-core:5.7.0`, `mockito-kotlin:5.1.0` | `mockito-core:5.23.0`, `mockito-kotlin:6.3.0` | ✓ FIXED |
| 3 | `API.md:153` | `androidx.test.ext:junit:1.2.1`, `androidx.test:rules:1.6.1` | `androidx.test.ext:junit:1.3.0`, `androidx.test:rules:1.7.0` | ✓ FIXED |
| 4 | `README.md:9` | Kotlin badge `2.2` | `2.3.21` | ✓ FIXED |
| 5 | `DEVELOPMENT.md:41` | 52 unit tests | 57 unit tests | ✓ FIXED |
| 6 | `DEVELOPMENT.md:58` | 22 E2E tests | 32 E2E tests | ✓ FIXED |
| 7 | `PLAN.md:56-68` | Omitted `QuickSettingsToggleE2eTest.kt` | Included in file listing | ✓ FIXED |
| 8 | `security-audit.md:242` | Stale file line counts | All counts refreshed | ✓ FIXED |

---

## Session 8 — Re-review (2026-09-22)

Scope: verify the previously open findings against current code (post PRs #118-#126, #146-#155); review the Glance 1.2.0
/ JaCoCo 0.8.15 / AGP 9.4.1 toolchain. Verified by reading all `app/src/main` sources and re-running `./gradlew lint
test` plus `connectedDebugAndroidTest` (Pixel_8_Pro, Android 16).

### Previously open findings — status re-verified

| # | Finding | Status now |
|---|---------|-----------|
| 20 | Redundant `.width(1.dp)` before `.size(1.dp, 30.dp)` in `SensorWidget.kt` | **✓ FIXED (PR #126)** — removed |
| 33 | Mic/Cam flows closed via `close()` skipping cleanup | **✓ FIXED (PR #126)** — all paths now `awaitClose { }` |
| 34 | `for`/`continue` loop in `BuildWidgetRemoteViews.kt` | **✓ FIXED (PR #126)** — now `.forEach` + `return@forEach` |
| 22 | `WidgetState` singleton has no encapsulation | **STILL OPEN** — public `@Volatile var`s unchanged |
| 36 | Indentation inconsistency in Glance modifier chain | **STILL OPEN** — `SensorWidget.kt:117` `.size(1.dp, 30.dp)` under-indented vs `.background` |
| 37 | All user-facing strings hardcoded | **STILL OPEN** — spans `AppInfoDialog`, `StatusDashboard`, `MonitoringService` ("Starting...", "Refresh", status text), `MainActivity` toast, icon `contentDescription`s (`strings.xml` only has `app_name`) |
| 39 | Unnecessary `@OptIn(ExperimentalCoroutinesApi)` | **STILL OPEN** — `SystemSensorRepository.kt:22,50`; `flatMapLatest` stable since coroutines 1.6.0 |

### New findings

**44. (Medium) `targetSdk` lags the current Android release**
- File: `app/build.gradle.kts:42`
- `targetSdk = 35` with `compileSdk = 37`; the E2E emulator runs Android 16 (API 36). Running on Android 16 with
  targetSdk 35 preserves legacy behavior, so the app never opts into Android 16 changes (predictive back, AppOps
  background enforcement, etc.). Recommend bumping `targetSdk` to 36, then re-running unit + E2E tests — especially the
  Mic/Cam background AppOps behavior the app documents as an Android 16 limitation, which target-level can change.
- **✓ FIXED (PR #158)** — `targetSdk = 36`; verified on Pixel_8_Pro_Android_17 (Android 17/API 37): lint + 57 unit
  tests pass, E2E green (31/0/1), installed APK reports targetSdk 36. No code changes needed beyond the value (see PR
  #158 impact table: no predictive-back surface, no orientation/resize locks, no NDK, edge-to-edge already handled).

**45. (Low) 2s polling restarts all four sensor flows and re-pushes widgets unconditionally**
- Files: `MainActivity.kt:64-70`, `SystemSensorRepository.kt:44-59`, `MonitoringService.kt:88-107`
- The foreground polling loop calls `viewModel.refresh()` → `refreshTrigger++` → `flatMapLatest` cancels and recreates
  **all four** flows, unregistering/re-registering the WiFi/BT broadcast receivers every 2s. `MonitoringService` then
  writes RemoteViews to both widgets and rebuilds the notification even when nothing changed. Only Mic/Cam need
  re-querying. Suggested fixes: a separate mic/cam-only refresh trigger, and/or a change-guard in `pushWidgetUpdate`
  that skips identical status maps.

**46. (Info) Glance 1.2.0 preview APIs unused**
- Glance 1.2.0 ships `GlanceAppWidget.providePreview`, `GlanceAppWidgetManager.setWidgetPreview`, and
  `MultiProcessGlanceAppWidget`, none of which are used. Optional enhancement; previews improve widget picker UX.

**47. (Info) AGENTS.md toolchain table is stale**
- **✓ FIXED (PR #159)** — `AGENTS.md`, `docs/API.md`, `docs/DEVELOPMENT.md`, `docs/PLAN.md`, and the README Kotlin badge
  now match the actual toolchain: `targetSdk 36`, AGP 9.4.1, Gradle 9.7.1, Kotlin 2.4.20. Was: AGP 9.2.1 / Gradle
  9.5.1 / targetSdk 35 / Kotlin 2.3.21. Doc accuracy issue only.

**48. (Info) `widgetSpacing` fix — `SensorStatus` color duplication**
- No change; colors correctly centralized in `SensorStatus` (`ACTIVE_COLOR` etc.) and reused by both Compose
  (`Color(status.color)`) and RemoteViews (`status.color`), so no divergence risk. Keeping as positive confirmation.

**49. (Medium—tracking) CodeQL/SAST removed from CI (`0356d1e`)**
- CodeQL was added in PR #104 but removed because CodeQL had not yet added Kotlin 2.4.0 support (PR #112 had also
  accidentally gutted the init/autobuild/analyze steps, so it was already a no-op). `.github/workflows/` now contains
  `android.yml`, `e2e.yml`, and `codeql.yml`.
- **✓ FIXED (PR #160)** — `codeql.yml` re-added. CodeQL's Java/Kotlin library **9.3.1** (bundle v2.27.1) added Kotlin
  2.4.20 support; `init` pins `tools:` to `codeql-bundle-v2.27.1` because the runner default (2.27.0) still caps at
  Kotlin `< 2.4.20` (drop the pin once the default catches up). Manual build (`./gradlew assembleDebug test`) avoids
  keystore-dependent release tasks so analysis also runs on fork PRs. Validated on the PR: CodeQL 2.27.1 database
  created, Kotlin 2.4.20 extracted, SARIF uploaded, **0 alerts**.

**50. (Info) Android 17 emulator — `@Ignore`'d class reported as empty `null` failure in JUnit XML**
- On the `Pixel_8_Pro_Android_17` AVD (Android 17 / API 37, `system-images;android-37.0;google_apis_playstore_ps16k`),
  the instrumentation runner correctly ignores the class-level `@Ignore` on `PermissionRefreshE2eTest`
  (`logcat` TestRunner: `31 tests, 0 failed, 1 ignored`; exit code 0; `BUILD SUCCESSFUL`) **but** serializes the
  ignored class into the JUnit XML as `<testcase name="null"><failure/></testcase>` (empty body, `time≈0.001`).
- The XML `failures` count is 1 even though no test code ran (the forbidden `pm revoke` never executes). AGP scores the
  run from the runner exit code, so `connectedDebugAndroidTest` stays green. Cosmetic-only; isolated runs of the class
  produce the same artifact. No fix applied. If CI dashboards ever key on XML failures, replace the class-level
  `@Ignore` with a runtime `Assume.assumeTrue(false, ...)` skip.

**51. (Info) Add Semgrep as third SAST layer**
- CodeQL (re-added in #49/#160) covers data-flow/global analysis; Semgrep adds source-based SAST (tree-sitter parser,
  no Kotlin-version lag). `p/android` pack does not exist (HTTP 404) — used `p/kotlin` + `p/java` + `p/owasp-top-ten`
  instead (~560 rules). The `semgrep/semgrep-action` wrapper is deprecated; the native path is the pinned
  `semgrep/semgrep` container + `github/codeql-action/upload-sarif`.
- **✓ DONE (PR #161)** — `.github/workflows/semgrep.yml` + `.semgrepignore` added. Token-free (`semgrep scan`,
  `--metrics=off`, no `SEMGREP_APP_TOKEN`), no `--error` (findings surface in the Security tab as category `semgrep`
  without failing CI), `if: github.actor != 'dependabot[bot]'`. First scan: 560 rules → 22 findings, all expected:
  19 `github-actions-mutable-action-tag` on workflow `@vX` action tags (kept mutable so Dependabot tracks them), 2
  `dependabot-missing-cooldown`, and 1 `exported_activity` on the `MainActivity` launcher export (must be exported).
  All 22 **dismissed via the code-scanning API** (09-2026, per-type reasons; rules remain active, new drift resurfaces).
  CI stays green.
  Secret-scanning posture verified: `secret_scanning` + push protection + Dependabot security updates already enabled;
  enabling non-provider patterns + validity checks was **attempted via API but gated** (org/Advanced-Security level, not
  settable per-repo for a personal public repo).

**52. (Info) Add GitHub Dependency Review as a pre-merge dependency gate**
- Dependabot alerts only after code lands on `main`; nothing prevented a PR from *introducing* a vulnerable or
  denied-license dependency. GitHub's `actions/dependency-review-action` diffs the dependency change in each PR
  (consuming the dependency graph fed by the Automatic Dependency Submission check) and can block the merge.
- **✓ DONE (PR #163)** — `.github/workflows/dependency-review.yml` added: `fail-on-severity: moderate`, `license-check:
  true`, `comment-summary-in-pr: always`, `pull-requests: write` for the summary comment. Registered as a **required
  status check** (context `dependency-review`) in the ProtectBranches ruleset — the first required status check there
  (the ruleset previously enforced PR/code-owner/CodeQL rules only). Passed on the PR (deps clean).

### Toolchain re-verified (2026-09-22)

| Component | Version | Notes |
|-----------|---------|-------|
| AGP | 9.4.1 | Requires Gradle ≥ 9.6 (have 9.7.1); max API 37 ✓ |
| Gradle wrapper | 9.7.1 | Current stable |
| Kotlin / compose plugin | 2.4.20 | Current stable |
| Glance | 1.2.0 | Bumped in PR #155; minSdk 23 ≤ 26 ✓; E2E passes |
| JaCoCo tool | 0.8.15 | Bumped in PR #155; unit tests + coverage clean |
| All other deps | latest stable | Verified against Google Maven / Maven Central |

---

## Build & CI Health

| Check | Status |
|-------|--------|
| `./gradlew build` | ✅ Passes |
| `./gradlew lint` | ✅ Clean (no warnings) |
| `./gradlew test` | ✅ All 57 unit tests pass |
| `./gradlew connectedDebugAndroidTest` | ✅ E2E tests pass (1 @Ignored) |
| GitHub Actions workflow | ✅ `permissions: contents: read`, guarded keystore steps |

### CI Issues — All Resolved

| # | Severity | Issue | Status |
|---|----------|-------|--------|
| 1 | High | `build` step runs lint+test 3x (via `./gradlew build`, then `./gradlew lint`, then `./gradlew test`) | **✓ FIXED (PR #104)** — uses `assembleDebug` instead |
| 2 | Medium | No CodeQL/sast workflow file | **✓ FIXED (PR #160)** — re-added via `.github/workflows/codeql.yml`; Kotlin 2.4.20 now supported (Java/Kotlin lib 9.3.1 in bundle v2.27.1, tools-pinned). Validated on the PR (see finding 49) |
| 3 | Medium | No E2E tests in CI | **✓ FIXED** — weekly scheduled workflow via `.github/workflows/e2e.yml` |
| 4 | Medium | Secrets written via shell heredoc in CI | **✓ FIXED (PR #104)** — uses direct `echo` into file |
| 5 | Low | Dependabot only monitors Gradle, not GitHub Actions | **✓ FIXED (PR #104)** — `github-actions` entry added |
| 6 | Info | Upload release APK before lint/test run | **✓ FIXED (PR #104)** — `if: success()` guard added |
| 7 | Info | JDK 17 in CI vs JDK 21 in gradle-daemon-jvm.properties | **✓ FIXED (PR #104)** — CI now uses JDK 21 |
| 8 | Low | Single SAST layer (CodeQL) only | **✓ FIXED (PR #161)** — Semgrep added (source-based, no Kotlin-version lag). See finding 51 |
| 9 | Low | No pre-merge dependency gate (Dependabot alerts only post-merge) | **✓ FIXED (PR #163)** — GitHub Dependency Review added (`@v4`, `fail-on-severity: moderate`, `license-check: true`). See finding 52 |

---

## Summary

The project is in strong shape. The architecture is clean, security posture is sound, and documentation is
comprehensive. Session 8 (2026-09-22) verified that the previous open items #20/#33/#34 were fixed by the style cleanup
(PR #126) and confirmed the remaining open items plus new findings:

- **0 Medium security issues.** #44 (`targetSdk` → 36) was **resolved in PR #158** (verified on Android 17 emulator);
  #49 (CodeQL/SAST gap) was **resolved in PR #160** (re-added with Kotlin 2.4.20 support); #51 (additional SAST layer)
  was **resolved in PR #161** (Semgrep added, findings surface in the Security tab, CI stays green); #52 (pre-merge
  dependency gate) was **resolved in PR #163** (GitHub Dependency Review, first required status check in ruleset).
- **1 Medium code quality:** aggressive 2s polling loop in `MainActivity` (by design, with efficiency gap #45).
- **Open (Low/Info):** #22 `WidgetState` encapsulation, #36 Glance indentation, #37 hardcoded strings, #39 unnecessary
  `@OptIn`; new #45 (polling/write churn), #46 (Glance previews unused), #48 (positive confirmation of centralized
  colors), #50 (Android 17 XML `@Ignore` reporting quirk, cosmetic). #47 (stale AGENTS.md toolchain table) was
  **resolved in PR #159**.
- **Testing:** still 57 unit tests, 32 E2E tests (1 @Ignored). `lint`, `test`, `connectedDebugAndroidTest` all pass.
- **All findings from previous review sessions remain resolved.** No regressions in previously fixed areas.
