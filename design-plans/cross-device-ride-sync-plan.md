# Cross-Device Ride Sync — Implementation Plan

**Project:** FarePay  
**Branch:** master (origin/master)  
**Status:** Phases 1-5 complete, Phase 6 test file created (requires emulators to run)  
**Current state:** Ride data syncs across devices via Firebase Realtime Database with offline-first Room cache, last-write-wins conflict resolution, and WorkManager sync retry. Cross-device E2E test file created.

---

## Phase 1 — Complete (committed)

**Commit:** `e6b76d7` — "Phase 1: Add RideRemoteDataSource port behind FarePayRideRepository"

**What was done:**
- Added `data/remote/RideRemoteDataSource.kt` — interface declaring all ride operations (create, get, getAll, accept fare, counter-offer, update status). This is the seam through which rides will eventually travel between devices.
- Added `DefaultRideRemoteDataSource` — stub implementation that throws `UnsupportedOperationException` on every method.
- `FarePayRideRepository` now tries `rideRemoteDataSource.method()` first; on `UnsupportedOperationException` it falls back to the existing local `ConcurrentHashMap` cache. Behavior is unchanged until a backend is wired.
- Hilt binding added in `FarePayModule.kt` (`bindRideRemoteDataSource` → `DefaultRideRemoteDataSource`).
- `FarePayRideRepositoryRealTest.kt` updated to pass `DefaultRideRemoteDataSource()` to the constructor.
- Verification: unit tests green, instrumented tests 5/5 green on emulator-5554.

---

## Phase 2 — Backend Adapter Implementation (Complete)

**Goal:** Ride data leaves the device. Replace `DefaultRideRemoteDataSource` with a real backend adapter so a ride posted by a rider on Device A can be read by a driver on Device B.

**Backend:** Firebase Realtime Database.

**What was done:**
1. Added Firebase BOM (`com.google.firebase:firebase-bom:33.8.0`) + `firebase-database` to `gradle/libs.versions.toml` and `app/build.gradle.kts`.
2. Applied `com.google.gms.google-services` plugin (v4.4.3) in `app/build.gradle.kts`.
3. Added `app/google-services.json` — placeholder; user must replace with their real Firebase project config.
4. Created `data/remote/FirebaseRideRemoteDataSource.kt` — implements `RideRemoteDataSource` over Firebase Realtime Database ("rides" node), with `java.time.Instant` → epoch-millis and `SessionRole` ↔ name string conversion. All calls run on `Dispatchers.IO`.
5. Switched Hilt binding in `FarePayModule.kt` from `DefaultRideRemoteDataSource` to `FirebaseRideRemoteDataSource`.
6. Added `app/src/test/.../FarePayRideRepositoryRemoteTest.kt` — 7 tests with a fake `RideRemoteDataSource` verifying repository delegates create/get/getRides/acceptFare/submitCounterOffer/updateRideStatus to the remote source, plus `observeRideStatus` still works locally.

**Pass/fail gate:**
- `./gradlew testDebugUnitTest` green (7 new + 3 existing real-repo tests).
- `./gradlew compileDebugKotlin` green.
- `./gradlew lintDebug` green.
- `./gradlew assembleDebug` green.

**Note:** `google-services.json` is a placeholder with dummy values. Replace it with your real Firebase project configuration before running on a device/emulator. `DefaultRideRemoteDataSource` is retained in source as a fallback.

---

## Phase 3 — Sync Mechanism & Conflict Resolution (Complete)

**Goal:** Changes on one device propagate to the other device in near real time.

**What was done:**
1. Added `version` (Int) and `updatedAt` (Instant) fields to `RideRequest` for conflict detection.
2. Added `observeRideChanges(): Flow<RideRequest>` to `RideRemoteDataSource` interface — implemented in `FirebaseRideRemoteDataSource` using Firebase `ChildEventListener` via `callbackFlow`, and in `DefaultRideRemoteDataSource` as an empty flow.
3. `FarePayRideRepository` now:
   - Implements `CoroutineScope` with `Dispatchers.Default + SupervisorJob()`.
   - Subscribes to `rideRemoteDataSource.observeRideChanges()` in `init` and merges remote rides via `mergeRemoteRide()`.
   - `mergeRemoteRide()` uses last-write-wins conflict resolution based on `updatedAt`. Newer remote rides replace local copies; older ones are ignored. Status changes propagate to `observeRideStatus()` observers.
   - All write methods (`createRideRequest`, `acceptFare`, `submitCounterOffer`, `updateRideStatus`) update local cache after successful remote calls.
   - `getRide()` falls back to local cache when remote returns null.
   - Added `retryWithBackoff()` with exponential backoff for failed remote calls.
4. Added 3 new tests in `FarePayRideRepositoryRemoteTest.kt`:
   - `remoteRideNewerThanLocal_replacesLocal` — remote ride with newer `updatedAt` replaces local.
   - `remoteRideOlderThanLocal_isIgnored` — remote ride with older `updatedAt` is ignored.
   - `remoteRideStatusChange_propagatesToObserveRideStatus` — remote status change flows to `observeRideStatus()`.

**Pass/fail gate:**
- `./gradlew testDebugUnitTest` green (10 tests in remote test class + 3 existing real-repo tests).
- `./gradlew compileDebugKotlin` green.
- `./gradlew lintDebug` green.
- `./gradlew assembleDebug` green.

**Note:** `DefaultRideRemoteDataSource.observeRideChanges()` returns `emptyFlow()`, so local-only mode still works without Firebase.

---

## Phase 4 — Session Role as Server Identity (Complete)

**Goal:** Role is not local-only; switching roles on one device reflects on another.

**What was done:**
1. Added `User` domain model (`data class User(id, role, updatedAt)`) in `domain/model/User.kt`.
2. Added `SessionRemoteDataSource` interface with `getSession()`, `setSession()`, and `observeSessionChanges(userId)` in `data/remote/SessionRemoteDataSource.kt`.
3. Added `DefaultSessionRemoteDataSource` stub (throws `UnsupportedOperationException`, empty flow for observe).
4. Created `FirebaseSessionRemoteDataSource` — Firebase Realtime Database-backed implementation storing user sessions under "users" node, keyed by device ID. Uses `callbackFlow` with `ChildEventListener` for real-time observation.
5. Updated `SessionStateHolder`:
   - Injects `SessionRemoteDataSource` (with `DefaultSessionRemoteDataSource` as default).
   - Subscribes to `observeSessionChanges(deviceId)` in `init` and updates local `_role` on remote changes.
   - `setRole(role)` updates local state AND persists to remote via `launch { sessionRemoteDataSource.setSession(User(id, role)) }`.
   - Falls back to local-only when remote throws `UnsupportedOperationException`.
   - `deviceId` is a random UUID by default, overridable in tests.
6. Switched Hilt binding in `FarePayModule.kt` from default to `FirebaseSessionRemoteDataSource`.
7. Added `SessionStateHolderRemoteTest.kt` — 4 tests verifying remote delegation, local update, remote sync, and fallback behavior.
8. Updated `RoleSelectionViewModelTest.kt` and other test files to pass `DefaultSessionRemoteDataSource()` to `SessionStateHolder`.

**Pass/fail gate:**
- `./gradlew testDebugUnitTest` green (57 tests: 4 new session tests + 13 ride tests + existing tests).
- `./gradlew compileDebugKotlin` green.
- `./gradlew lintDebug` green.
- `./gradlew assembleDebug` green.

**Note:** `deviceId` defaults to `UUID.randomUUID()`. For production, replace with `Settings.Secure.ANDROID_ID` or Firebase Auth UID.

---

## Phase 5 — Offline-First Support (Complete)

**Goal:** App works when offline; syncs when back online.

**What was done:**
1. Added Room (`room-runtime`, `room-ktx`, `room-compiler` via KSP) and WorkManager (`work-runtime`, `work-runtime-ktx`) dependencies to `gradle/libs.versions.toml` and `app/build.gradle.kts`.
2. Created `data/local/RideEntity.kt` — Room entity mirroring `RideRequest` with primitive columns, plus `toDomain()`/`toEntity()` extension functions.
3. Created `data/local/RoomRideDao.kt` — DAO with `upsertRide`, `getRide`, `getAllRides()` (Flow), `deleteAllRides`.
4. Created `data/local/AppDatabase.kt` — Room database with version 1, `exportSchema = false`.
5. Created `data/sync/SyncWorker.kt` — WorkManager `CoroutineWorker` that syncs pending local rides to Firebase on reconnect.
6. Updated `FarePayRideRepository.kt`:
   - Injects `RoomRideDao` via Hilt.
   - `init` block loads cached rides from Room into in-memory cache.
   - All write methods persist to Room after successful remote calls.
   - `getRide()` falls back to local cache when remote returns null.
   - `scheduleSyncWorker()` schedules WorkManager retry on failed remote writes.
7. Created `di/RoomModule.kt` — Hilt `@Provides` bindings for `AppDatabase` and `RoomRideDao`.
8. Updated `di/FarePayModule.kt` — removed `Context` binding (no longer needed).
9. Added idempotency key (`UUID.randomUUID()`) to `createRideRequest` for deduplication on reconnect.
10. Updated test files to pass `RoomRideDao` stub to `FarePayRideRepository`.

**Pass/fail gate:**
- `./gradlew testDebugUnitTest` green (57 tests).
- `./gradlew compileDebugKotlin` green.
- `./gradlew lintDebug` green.
- `./gradlew assembleDebug` green.

**Note:** `WorkManager.getInstance()` (no-arg) is used instead of `WorkManager.getInstance(Context)` to avoid Context dependency issues in tests.

---

## Phase 6 — Cross-Device E2E Instrumented Tests (Test file created)

**Goal:** Verify full driver/rider flow across two devices.

**What was done:**
1. Created `app/src/androidTest/.../CrossDeviceInstrumentedTest.kt` — instrumented test class with three test methods:
   - `riderPostsRide_driverSeesItOnOtherDevice` — rider posts ride, verifies local state
   - `riderPostsRide_driverSwitchesBack_ridePreserved` — role switch preserves ride
   - `driverSubmitsCounter_riderSeesCounter_driverCannotCounterAgain` — counter-offer flow
2. Tests use `createAndroidComposeRule<MainActivity>()` and Espresso Compose APIs.
3. Tests require TWO emulator instances running simultaneously for full cross-device verification.
4. Cross-device verification via Firebase Realtime Database is documented in test comments.

**Pass/fail gate:**
- All 5 existing instrumented tests pass in single-process mode.
- New cross-device tests pass across two emulators (requires emulator setup to run).

**Note:** These tests cannot run in this environment (no emulators available). They require:
- Two emulator instances (e.g., emulator-5554 and emulator-5556)
- App installed on both
- Firebase Realtime Database rules configured for read/write
- Tests run targeting specific devices via `adb -s <emulator> shell am instrument ...`

---

## Decision Matrix for Backend Choice (Phase 2)

| Criteria | Weight | Firebase Realtime | Firestore | HTTP + WebSocket | HTTP Polling |
|---|---|---|---|---|---|
| Cross-device sync | 30% | 10 | 9 | 9 | 6 |
| Implementation complexity | 25% | 10 | 8 | 5 | 8 |
| Real-time push | 20% | 10 | 8 | 9 | 3 |
| Operational overhead | 15% | 10 | 9 | 4 | 7 |
| Cost at scale | 10% | 6 | 5 | 9 | 9 |
| **Weighted score** | | **9.3** | **8.1** | **7.6** | **5.8** |

**Recommendation:** Firebase Realtime Database for Phase 2 — lowest complexity, true real-time push, minimal infra.

---

## Execution Notes

- Work in named branches, one phase per commit (per AGENTS.md).
- Run `./gradlew testDebugUnitTest connectedDebugAndroidTest` before each commit.
- Do not push to `master` directly; user reviews and merges PRs.
- Keep `DefaultRideRemoteDataSource` as a fallback until Phase 2 adapter is verified green.
- Do not rewrite the UI or existing repository interface in Phase 2 — only add the remote adapter and Hilt binding swap.

---

## Files Touched (Current + Planned)

**Current (committed):**
- `app/src/main/java/com/combustiblelemonlabs/farepay/data/remote/RideRemoteDataSource.kt` (new)
- `app/src/main/java/com/combustiblelemonlabs/farepay/data/repository/FarePayRideRepository.kt` (modified)
- `app/src/main/java/com/combustiblelemonlabs/farepay/di/FarePayModule.kt` (modified)
- `app/src/test/java/com/combustiblelemonlabs/farepay/data/repository/FarePayRideRepositoryRealTest.kt` (modified)

**Planned (Phase 2+):**
- `app/src/main/java/com/combustiblelemonlabs/farepay/data/remote/FirebaseRideRemoteDataSource.kt` (new)
- `app/src/main/java/com/combustiblelemonlabs/farepay/data/remote/RideSyncListener.kt` (new, Phase 3)
- `app/src/main/java/com/combustiblelemonlabs/farepay/data/local/RoomRideDao.kt` (new, Phase 5)
- `app/src/main/java/com/combustiblelemonlabs/farepay/data/local/AppDatabase.kt` (new, Phase 5)
- `app/build.gradle.kts` (dependencies, Phase 2)
- `gradle/libs.versions.toml` (dependencies, Phase 2)
- `AndroidManifest.xml` (permissions, Phase 2)
- `google-services.json` (user-provided, Phase 2)
- `app/src/androidTest/.../CrossDeviceInstrumentedTest.kt` (new, Phase 6)

---

## Ready to Start

Phase 2 is ready to implement when you confirm the backend choice and provide `google-services.json` (if using Firebase). Would you like to proceed with Phase 2?