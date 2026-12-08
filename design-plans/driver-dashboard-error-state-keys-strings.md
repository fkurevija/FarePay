# Driver dashboard error display, LazyColumn keys, and strings.xml copy

Written against: 63aadc5 Complete ride negotiation flow with repositories, history, and adaptive layouts

## Evidence chain

- Surface: `app/src/main/java/com/combustiblelemonlabs/farepay/screens/DriverDashboardScreen.kt#L155-L210` (rides list + empty state), `DriverDashboardScreen.kt#L89-L146` (hardcoded copy).
- Problem: `uiState.error` is never shown and failures are silently discarded by the ViewModel, so drivers see nothing when ride loading fails. `LazyColumn` items lack stable `key = { it.id }`, causing inefficient recomposition. Filter labels, sort label ("Sort:"), and dropdown items are hardcoded inline instead of `strings.xml`.
- Design evidence: `DriverDashboardScreen.kt` never renders `uiState.error`; `items(uiState.rides)` has no `key`; inline strings "Sort:", "Highest Fare", etc.
- Owner: `DriverDashboardScreen` + `DriverDashboardViewModel`.
- Scope and affected surfaces: `DriverDashboardScreen.kt`, `DriverDashboardViewModel.kt`, `app/src/main/res/values/strings.xml`.
- Uncertainty: none.

## Design decision

1. Display `uiState.error` with a retry action in the dashboard body when loading fails.
2. Add `key = { it.id }` to `LazyColumn` items.
3. Move hardcoded copy ("Sort:", filter labels, dropdown items) to `strings.xml`.

## Reuse

- `strings.xml` — existing string resource file.
- `CircularProgressIndicator` loading state already present.
- Exemplar: `DriverDashboardScreen.kt#L155-L210` (rides list); `strings.xml` (existing string resources).

## Changes

1. `app/src/main/java/com/combustiblelemonlabs/farepay/screens/DriverDashboardScreen.kt`
   - Change: Add error state branch rendering `uiState.error` with retry button; add `key = { it.id }` to `LazyColumn` items; replace hardcoded copy with `stringResource(...)`.
   - Preserve: Filter chips, sort dropdown, ride cards, empty state.
   - Verify: Error visible with retry on load failure; stable list keys; all user-facing copy in `strings.xml`.
2. `app/src/main/java/com/combustiblelemonlabs/farepay/viewmodel/DriverDashboardViewModel.kt`
   - Change: Ensure `uiState.error` is populated on load failure (not silently discarded).
   - Preserve: Sort/filter logic, ride list.
   - Verify: `uiState.error` non-null after a repository failure.
3. `app/src/main/res/values/strings.xml`
   - Change: Add entries for "Sort:", filter labels, dropdown items.
   - Preserve: Existing strings.

## Scope

- Inherit: `AdaptiveDriverDashboardScreen` (shares `DriverDashboardScreen` content on phone).
- Verify: `DriverDashboardScreen.kt`, `DriverDashboardViewModel.kt`, `strings.xml`.
- Exclude: Tablet variant info card (separate layout concern).

## Validation

- Product: Drivers see errors with retry; list recomposes efficiently; copy is localizable.
- Interface: Load failure path; screen reader on retry button; filter/sort dropdown.
- System: No new component; no parallel pattern.
- Repository: `./gradlew testDebugUnitTest assembleDebug lintDebug` → BUILD SUCCESSFUL, 0 lint errors; `DriverDashboardViewModelTest` covers sort/filter.

## Stop conditions

- Stop if `DriverDashboardViewModel` error handling is moved to a shared repository-error pattern before this plan is applied.

## Design documentation

- Record error-state display convention (error branch + retry) if not already documented.
