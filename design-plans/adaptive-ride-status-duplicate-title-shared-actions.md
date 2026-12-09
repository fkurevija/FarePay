# Tablet ride status duplicate title and shared status actions

Written against: 63aadc5 Complete ride negotiation flow with repositories, history, and adaptive layouts

## Implementation status

- Duplicate tablet title: **not present** — `RideDetailsTabletCard` has no title `Text`; the tablet `Scaffold` top bar carries the screen title. Verified against current code.
- `StatusActions` extraction: **implemented in `5c0e7b4`**. Share/SOS row + `SosConfirmationDialog` extracted into `StatusActions(context, viewModel, shareTripTitle)` in `RideStatusScreen.kt`, used by both `RideStatusScreen` (phone) and `AdaptiveRideStatusScreen` (tablet). The previously duplicated inline `SafetyControlsRow` + `SosConfirmationDialog` blocks are removed from both files.

## Evidence chain

- Surface: `app/src/main/java/com/combustiblelemonlabs/farepay/screens/AdaptiveRideStatusScreen.kt#L73-L98` (tablet details card title) and `RideStatusScreen.kt` (shared phone content title); share/SOS UI duplicated across both files.
- Problem: The tablet details card shows `Text(ride_status_title, titleLarge)` while `RideStatusScreen` (the shared content composable) also renders its own title, producing two titles on one screen. Share/SOS action buttons and broadcast logic are duplicated between `RideStatusScreen` and `AdaptiveRideStatusScreen`.
- Design evidence: `AdaptiveRideStatusScreen.kt#L73-L98` title `Text`; `RideStatusScreen.kt` action buttons.
- Owner: `AdaptiveRideStatusScreen` + `RideStatusScreen`.
- Scope and affected surfaces: `AdaptiveRideStatusScreen.kt`, `RideStatusScreen.kt`.
- Uncertainty: none.

## Design decision

1. Duplicate tablet title: **no action needed** — `RideDetailsTabletCard` already has no duplicate title; tablet `Scaffold` top bar owns the screen title.
2. Extract shared `StatusActions` (share + SOS) composable — **implemented in `5c0e7b4`**. `StatusActions(context, viewModel, shareTripTitle)` in `RideStatusScreen.kt` encapsulates `SafetyControlsRow` + `SosConfirmationDialog` + dialog state. Both phone and tablet call it with their local `context`, `viewModel`, and `shareTripTitle`.

## Reuse

- `RideStatusScreen` — existing phone content with title and actions.
- Exemplar: `RideStatusScreen.kt` (title + share/SOS actions to be shared).

## Changes

1. `app/src/main/java/com/combustiblelemonlabs/farepay/screens/RideStatusScreen.kt` (commit `5c0e7b4`)
   - Added `StatusActions(context, viewModel, shareTripTitle)` composable encapsulating `SafetyControlsRow` + `SosConfirmationDialog` + dialog state.
   - Replaced inline `SafetyControlsRow` + `SosConfirmationDialog` block with `StatusActions(...)` call.
   - Removed now-unused `showSosDialog` local state.
2. `app/src/main/java/com/combustiblelemonlabs/farepay/screens/AdaptiveRideStatusScreen.kt` (commit `5c0e7b4`)
   - Replaced inline `SafetyControlsRow` + `SosConfirmationDialog` block with `StatusActions(...)` call.
   - Removed now-unused `showSosDialog` local state.

## Scope

- Inherit: `AdaptiveRideStatusScreen` tablet pane; `RideStatusScreen` phone content.
- Verify: Tablet and phone ride status screens.
- Exclude: Other status-related screens.

## Validation

- Product: Tablet status screen has one title; share/SOS UI is consistent across phone and tablet.
- Interface: Tablet (840×600) and phone viewports; share/SOS interactions.
- System: New shared `StatusActions` composable; no parallel pattern.
- Repository: `./gradlew testDebugUnitTest assembleDebug lintDebug` → BUILD SUCCESSFUL, 0 lint errors.

## Stop conditions

- Stop if `RideStatusScreen` content is split into phone/tablet-specific variants before extraction.

## Design documentation

- None required; local extraction and title dedup.
