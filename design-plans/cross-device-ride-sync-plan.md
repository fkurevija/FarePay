# Cross-Device Ride Sync — Implementation Plan

**Project:** FarePay  
**Branch:** master (origin/master)  
**Status:** Phase 1 complete (`e6b76d7`), Phases 2-6 not started  
**Current state:** Ride requests live in a single-process `ConcurrentHashMap` inside `FarePayRideRepository`. They cannot cross devices.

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

## Phase 2 — Backend Adapter Implementation

**Goal:** Ride data leaves the device. Replace `DefaultRideRemoteDataSource` with a real backend adapter so a ride posted by a rider on Device A can be read by a driver on Device B.

**Recommended backend:** Firebase Realtime Database (lowest complexity, true real-time push, minimal infra). Alternatives: Firestore, HTTP + WebSocket, HTTP polling.

**Steps:**
1. Add Firebase BOM + Firebase Database dependency to `gradle/libs.versions.toml` and `app/build.gradle.kts`.
2. Add `google-services.json` (user provides) and apply `com.google.gms.google-services` plugin.
3. Create `FirebaseRideRemoteDataSource` in `data/remote/` implementing `RideRemoteDataSource`, wrapping Firebase SDK calls.
4. Add network permission + security config to `AndroidManifest.xml` if missing.
5. Switch Hilt binding in `FarePayModule.kt` from `DefaultRideRemoteDataSource` to `FirebaseRideRemoteDataSource` (or gate behind a build flavor/debug build).
6. Add unit tests with a fake `RideRemoteDataSource` verifying `FarePayRideRepository` delegates create/get/accept/counter/status to the remote source.

**Pass/fail gate:**
- `./gradlew testDebugUnitTest` green.
- `compileDebugKotlin` green.
- A fake-remote unit test confirms `createRideRequest` on the repository calls through to the remote source (not just local cache) when the remote source is implemented.

---

## Phase 3 — Sync Mechanism & Conflict Resolution

**Goal:** Changes on one device propagate to the other device in near real time.

**Steps:**
1. Add a ride-change listener/flow on the remote source (Firebase `addChildEventListener` or equivalent) exposed as a `Flow`/`StateFlow` from `RideRemoteDataSource`.
2. `FarePayRideRepository.observeRideStatus()` emits remote updates in addition to local `MutableStateFlow` changes.
3. Add `version` / `updatedAt` fields to `RideRequest` for conflict detection (last-write-wins or versioned rides).
4. Add retry with exponential backoff for failed remote calls.
5. Instrumented test: create ride on emulator A, verify it appears on emulator B (separate process).

**Pass/fail gate:**
- Cross-emulator instrumented test passes (ride created on emulator A visible on emulator B).
- Repository emits remote status changes to local `observeRideStatus()` observers.

---

## Phase 4 — Session Role as Server Identity

**Goal:** Role is not local-only; switching roles on one device reflects on another.

**Steps:**
1. Add `User`/`Driver` identity (auth or device ID) to remote source.
2. `SessionStateHolder.role` derives from remote session, not just local `MutableStateFlow`.
3. Role switch writes to backend; other devices observe the change via the sync mechanism from Phase 3.
4. Update instrumented tests to set role via remote, not just `SessionStateHolder.instance.setRole()`.

**Pass/fail gate:**
- Role switch on emulator A visible on emulator B.
- `SessionStateHolder` test hook still works for single-process tests.

---

## Phase 5 — Offline-First Support

**Goal:** App works when offline; syncs when back online.

**Steps:**
1. Add Room DB as local persistent cache (ride requests, negotiations, status).
2. `FarePayRideRepository` reads from Room first, then remote; writes to both.
3. Add WorkManager sync worker to retry failed remote writes when connectivity returns.
4. Handle duplicate ride creation on reconnect (idempotency keys).

**Pass/fail gate:**
- App creates a ride offline, reopens later, ride persists.
- Remote sync happens on reconnect without data loss.

---

## Phase 6 — Cross-Device E2E Instrumented Tests

**Goal:** Verify full driver/rider flow across two devices.

**Steps:**
1. Set up two emulator instances (or device + emulator).
2. Test: Rider posts ride on emulator A → Driver sees it on emulator B → Driver accepts → Rider sees "Accepted" → Driver starts → Rider sees "In Progress" → Driver completes → Rider sees "Completed".
3. Test: Rider counters → Driver sees counter → Driver can't counter again.
4. Test: Role switch on one device clears pending ride on both.

**Pass/fail gate:**
- All 5 existing instrumented tests pass in single-process mode.
- New cross-device tests pass across two emulators.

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