# Status notification banner Compose state and color

Written against: 63aadc5 Complete ride negotiation flow with repositories, history, and adaptive layouts

## Evidence chain

- Surface: `app/src/main/java/com/combustiblelemonlabs/farepay/MainActivity.kt#L55` and `ui/components/StatusNotificationBanner.kt`.
- Problem: Previously `BannerHolder.message` was a plain `var` mutated outside recomposition, so the banner never appeared; it was also styled as error red for every message. Fixed in the working tree: `bannerMessage by remember { mutableStateOf<String?>(null) }` and `primaryContainer` color. This plan documents the completed correction.
- Design evidence: `MainActivity.kt#L55` (state hoisting); `StatusNotificationBanner.kt` (primaryContainer card color).
- Owner: `MainActivity` + `StatusNotificationBanner`.
- Scope and affected surfaces: `MainActivity.kt`, `ui/components/StatusNotificationBanner.kt`.
- Uncertainty: none.

## Design decision

Hoist banner message into Compose state (`mutableStateOf`) so mutations trigger recomposition; style the banner with `primaryContainer` instead of error red so it reads as informational, not a failure.

## Reuse

- `remember { mutableStateOf<>() }` — standard Compose state hoisting.
- `MaterialTheme.colorScheme.primaryContainer` — existing theme token.
- Exemplar: `MainActivity.kt#L55` (banner state); `StatusNotificationBanner.kt` (primaryContainer card).

## Changes

Already applied in the working tree:
1. `MainActivity.kt` — `var bannerMessage by remember { mutableStateOf<String?>(null) }` replaced `BannerHolder`.
2. `StatusNotificationBanner.kt` — `primaryContainer` card color replaced error styling.

## Scope

- Inherit: All routes that set `bannerMessage` (FareNegotiation, RideStatus).
- Verify: Banner appears on negotiation/status transitions; dismiss clears it.
- Exclude: Other UI surfaces.

## Validation

- Product: Banner appears and dismisses correctly on status changes.
- Interface: Accepted/rejected/matched negotiation statuses; ride status transitions.
- System: No new component; no parallel pattern.
- Repository: `./gradlew testDebugUnitTest assembleDebug lintDebug` → BUILD SUCCESSFUL, 0 lint errors.

## Stop conditions

- None; plan documents an already-applied fix.

## Design documentation

- None required; local state/color correction.
