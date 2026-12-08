# Ride request scrollable root and duplicate title removal

Written against: 63aadc5 Complete ride negotiation flow with repositories, history, and adaptive layouts

## Evidence chain

- Surface: `app/src/main/java/com/combustiblelemonlabs/farepay/screens/RideRequestScreen.kt#L76-L81` (root Column) and `RideRequestScreen.kt` headline `Text`.
- Problem: The root `Column` uses `fillMaxSize()` without `verticalScroll(rememberScrollState())`, so the "Post Ride Request" button clips off-screen on small phones, in landscape, or with the soft keyboard open (`adjustResize`). A second headline `Text(ride_request_title)` duplicates the app-bar `TopAppBar` title.
- Design evidence: `RideRequestScreen.kt#L76-L81` root `Column` has no vertical scroll; a headline `Text` repeats the screen title already shown in `TopAppBar`.
- Owner: `RideRequestScreen`
- Scope and affected surfaces: `RideRequestScreen.kt` only (phone variant; tablet delegates to `AdaptiveRideRequestScreen`).
- Uncertainty: none.

## Design decision

Wrap the root `Column` content in `Modifier.verticalScroll(rememberScrollState())` with bottom content padding so actions remain reachable. Remove the redundant headline `Text` since the `TopAppBar` already names the screen. No new tokens or components.

## Reuse

- `rememberScrollState()` — standard Compose scrolling primitive.
- Exemplar: `RideRequestScreen.kt#L76-L81` (root Column to be made scrollable).

## Changes

1. `app/src/main/java/com/combustiblelemonlabs/farepay/screens/RideRequestScreen.kt`
   - Change: Add `Modifier.verticalScroll(rememberScrollState())` to the root `Column`; add bottom content padding (`16.dp`); remove the duplicate headline `Text(ride_request_title)`.
   - Preserve: Pickup/dropoff/fare fields, "Post Ride Request" button, navigation target `FareNegotiationRoute`.
   - Verify: Primary action button is reachable on small phones with the keyboard open; only one title per screen.

## Scope

- Inherit: `AdaptiveRideRequestScreen` (delegates to `RideRequestScreen` on phone).
- Verify: `RideRequestScreen.kt` only.
- Exclude: Tablet variant (`AdaptiveRideRequestTablet`) which lays content side-by-side.

## Validation

- Product: Ride request form is fully scrollable; single title per screen.
- Interface: Small phone, landscape, soft-keyboard-open (`adjustResize`).
- System: No new component; no parallel pattern.
- Repository: `./gradlew testDebugUnitTest assembleDebug lintDebug` → BUILD SUCCESSFUL, 0 lint errors.

## Stop conditions

- Stop if `RideRequestScreen` is replaced by a shared `RideRequestContent` composable before this plan is applied.

## Design documentation

- None required; local layout/copy correction.
