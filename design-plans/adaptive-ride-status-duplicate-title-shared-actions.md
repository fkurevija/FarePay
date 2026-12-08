# Tablet ride status duplicate title and shared status actions

Written against: 63aadc5 Complete ride negotiation flow with repositories, history, and adaptive layouts

## Evidence chain

- Surface: `app/src/main/java/com/combustiblelemonlabs/farepay/screens/AdaptiveRideStatusScreen.kt#L73-L98` (tablet details card title) and `RideStatusScreen.kt` (shared phone content title); share/SOS UI duplicated across both files.
- Problem: The tablet details card shows `Text(ride_status_title, titleLarge)` while `RideStatusScreen` (the shared content composable) also renders its own title, producing two titles on one screen. Share/SOS action buttons and broadcast logic are duplicated between `RideStatusScreen` and `AdaptiveRideStatusScreen`.
- Design evidence: `AdaptiveRideStatusScreen.kt#L73-L98` title `Text`; `RideStatusScreen.kt` action buttons.
- Owner: `AdaptiveRideStatusScreen` + `RideStatusScreen`.
- Scope and affected surfaces: `AdaptiveRideStatusScreen.kt`, `RideStatusScreen.kt`.
- Uncertainty: none.

## Design decision

Remove one title — keep the title in the shared `RideStatusScreen` content and remove the duplicate from the tablet details card. Extract shared `StatusActions` (share + SOS) composable used by both phone and tablet so actions are defined once.

## Reuse

- `RideStatusScreen` — existing phone content with title and actions.
- Exemplar: `RideStatusScreen.kt` (title + share/SOS actions to be shared).

## Changes

1. `app/src/main/java/com/combustiblelemonlabs/farepay/screens/AdaptiveRideStatusScreen.kt`
   - Change: Remove the duplicate `Text(ride_status_title)` from the tablet details card; use shared `StatusActions` for share/SOS.
   - Preserve: Tablet two-pane layout, route data, navigation behavior.
   - Verify: Single title on tablet status screen; share/SOS defined once.
2. `app/src/main/java/com/combustiblelemonlabs/farepay/screens/RideStatusScreen.kt`
   - Change: Extract `StatusActions` composable (share + SOS) from inline UI.
   - Preserve: All phone behavior.
   - Verify: `StatusActions` reusable by tablet variant.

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
