# Ride status scroll, stepper accessibility, and SOS broadcast scoping

Written against: 63aadc5 Complete ride negotiation flow with repositories, history, and adaptive layouts

## Evidence chain

- Surface: `app/src/main/java/com/combustiblelemonlabs/farepay/screens/RideStatusScreen.kt#L115-L120` (root Column), `RideStatusScreen.kt` stepper, `RideStatusScreen.kt#L98-L101` (SOS broadcast).
- Problem: Root `Column` is not scrollable, clipping SOS/Share buttons on small screens. `RideStatusStepper` step icons have `contentDescription = null` and connector `Box`es have no background color, so the stepper is invisible to screen readers and lacks visual progression. `sendBroadcast(Intent("...SOS_ALERT").putExtra("tripDetails", ...))` broadcasts pickup/dropoff/driver/fare without `setPackage()`, so any installed app can intercept trip details.
- Design evidence: `RideStatusScreen.kt#L115-L120` root `Column` has no vertical scroll; stepper icons lack `contentDescription`; connector boxes are uncolored; SOS broadcast is unscoped.
- Owner: `RideStatusScreen`.
- Scope and affected surfaces: `RideStatusScreen.kt` only.
- Uncertainty: none.

## Design decision

1. Add `verticalScroll(rememberScrollState())` to the root `Column`.
2. Add `contentDescription` to step icons, a colored connector `Box`, and per-step `semantics` so the stepper is perceivable by screen readers.
3. Scope the SOS broadcast with `setPackage(context.packageName)` (or move to an in-app event channel) so trip details do not leak to other apps.

## Reuse

- `rememberScrollState()` — standard Compose scrolling primitive.
- Material 3 `Icon` + `semantics` — existing accessibility pattern in the codebase.
- Exemplar: `RideStatusScreen.kt` stepper; `StatusNotificationBanner` dismiss button (existing `contentDescription`/button pattern).

## Changes

1. `app/src/main/java/com/combustiblelemonlabs/farepay/screens/RideStatusScreen.kt`
   - Change: Add `Modifier.verticalScroll(rememberScrollState())` to root `Column`; add `contentDescription` to step icons, colored connector `Box`, per-step `semantics`; scope SOS broadcast with `setPackage(context.packageName)`.
   - Preserve: Ride status display, driver info, share/SOS actions, navigation behavior.
   - Verify: SOS/Share buttons reachable on small phones; stepper announced by screen readers; SOS broadcast confined to the app.

## Scope

- Inherit: `AdaptiveRideStatusScreen` (shares `RideStatusScreen` content on phone).
- Verify: `RideStatusScreen.kt` only.
- Exclude: Tablet variant (`AdaptiveRideStatusScreen`) — separate plan.

## Validation

- Product: Ride status fully scrollable; stepper accessible; SOS leak contained.
- Interface: Small phone, soft-keyboard-open; screen reader traversal of stepper.
- System: No new component; no parallel pattern.
- Repository: `./gradlew testDebugUnitTest assembleDebug lintDebug` → BUILD SUCCESSFUL, 0 lint errors.

## Stop conditions

- Stop if the SOS mechanism moves to a dedicated safety module before this plan is applied.

## Design documentation

- Record SOS broadcast scoping convention in `AGENTS.md` if security patterns are documented there.
