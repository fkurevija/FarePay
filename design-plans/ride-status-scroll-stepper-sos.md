# Ride status scroll, stepper accessibility, and SOS broadcast scoping

Written against: 63aadc5 Complete ride negotiation flow with repositories, history, and adaptive layouts

## Implementation status

- Root `Column` scroll: already present (`verticalScroll(rememberScrollState())`) — verified, no change needed.
- SOS broadcast scoping: already present (`setPackage(context.packageName)`) — verified, no change needed.
- `RideStatusStepper` connector: **implemented in `177da03`**. The connector is now a single full-width 2.dp line at the circle's vertical center behind the steps (replacing the per-step underline under each circle). Each circle is filled with `surface`/`CircleShape` so the line hides behind the icon/number. Connector carries `outlineVariant` color; per-step semantics (`stateDescription` via `mergeDescendants`) and label colors were already correct.

## Evidence chain

- Surface: `app/src/main/java/com/combustiblelemonlabs/farepay/screens/RideStatusScreen.kt#L115-L120` (root Column), `RideStatusScreen.kt` stepper (`RideStatusStepper`), `RideStatusScreen.kt#L98-L101` (SOS broadcast).
- Problem (pre-fix): Root `Column` not scrollable, clipping SOS/Share buttons on small screens. `RideStatusStepper` connector `Box`es were per-step underlines with no background color, so the stepper lacked visual progression. SOS broadcast unscoped via `setPackage()`.
- Design evidence: root `Column` has `verticalScroll`; stepper connectors were uncolored per-step boxes; SOS broadcast lacked `setPackage`.
- Owner: `RideStatusScreen`.
- Scope and affected surfaces: `RideStatusScreen.kt` only.
- Uncertainty: none.

## Design decision

1. Add `verticalScroll(rememberScrollState())` to the root `Column` — **already present, no change.**
2. Stepper connector: implement as a single full-width 2.dp line at the circle's vertical center behind the steps (implemented in `177da03`), replacing the earlier per-step underline approach. Each circle filled with `surface`/`CircleShape` so the line hides behind icon/number. Per-step `stateDescription` semantics and label colors already correct — no `contentDescription` needed on individual icons (merged semantics handles announcement).
3. Scope the SOS broadcast with `setPackage(context.packageName)` — **already present, no change.**

## Reuse

- `rememberScrollState()` — standard Compose scrolling primitive.
- Material 3 `Icon` + `semantics` — existing accessibility pattern in the codebase.
- Exemplar: `RideStatusScreen.kt` stepper; `StatusNotificationBanner` dismiss button (existing `contentDescription`/button pattern).

## Changes

1. `app/src/main/java/com/combustiblelemonlabs/farepay/screens/RideStatusScreen.kt` (commit `177da03`)
   - Change: `RideStatusStepper` connector restructured into a single full-width line behind the steps at the circle's vertical center (replacing per-step underlines). Each circle given `surface`/`CircleShape` fill so the line hides behind the icon/number.
   - Preserved: root `Column` vertical scroll, step icons (`contentDescription = null` with merged `stateDescription` semantics), label colors, SOS `setPackage` scoping, ride status display, driver info, share/SOS actions, navigation behavior.
   - Verified: `assembleDebug`, `testDebugUnitTest`, `lintDebug` all BUILD SUCCESSFUL.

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
