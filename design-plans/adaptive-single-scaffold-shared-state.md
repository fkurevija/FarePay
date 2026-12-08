# Single Scaffold/TopAppBar per destination and shared ViewModel state across tablet panes

Written against: 63aadc5 Complete ride negotiation flow with repositories, history, and adaptive layouts

## Evidence chain

- Surface: `app/src/main/java/com/combustiblelemonlabs/farepay/screens/AdaptiveDriverDashboardScreen.kt#L68-L145`, `AdaptiveFareNegotiationScreen.kt#L60-L135`, `AdaptiveRideRequestScreen.kt#L80-L149`.
- Problem: Each tablet variant nests a second `Scaffold` + `TopAppBar` around content that already has its own `Scaffold`/`TopAppBar` on phone, producing stacked app bars. In `AdaptiveFareNegotiationTablet`, the left pane reads static `fareNegotiationRoute` data while the right pane reads `FareNegotiationViewModel` state, so panes can diverge.
- Design evidence: `Adaptive*Tablet` composables each declare `Scaffold(topBar = { TopAppBar(...) })`; left pane uses route data, right pane uses ViewModel `uiState`.
- Owner: `Adaptive*` screen files.
- Scope and affected surfaces: `AdaptiveDriverDashboardScreen.kt`, `AdaptiveFareNegotiationScreen.kt`, `AdaptiveRideRequestScreen.kt` (tablet variants only).
- Uncertainty: none.

## Design decision

Use a single `Scaffold`/`TopAppBar` per destination — remove the nested tablet `Scaffold`/`TopAppBar` and let the phone content composable own its app bar. Feed both tablet panes from the same ViewModel `uiState` so left/right panes stay in sync (no static route data in one pane, ViewModel in the other).

## Reuse

- `Scaffold` + `TopAppBar` — existing Material 3 pattern in `MainActivity` and phone screens.
- ViewModel `uiState` — existing state flow pattern.
- Exemplar: `AdaptiveFareNegotiationScreen.kt` (tablet variant with divergent state sources).

## Changes

1. `app/src/main/java/com/combustiblelemonlabs/farepay/screens/AdaptiveDriverDashboardScreen.kt`
   - Change: Remove nested `Scaffold`/`TopAppBar` in tablet variant; share phone `DriverDashboardScreen` content with a single top bar.
   - Preserve: Two-pane tablet layout, ride cards, navigation target.
   - Verify: One `TopAppBar` per destination; no stacked app bars.
2. `app/src/main/java/com/combustiblelemonlabs/farepay/screens/AdaptiveFareNegotiationScreen.kt`
   - Change: Remove nested `Scaffold`/`TopAppBar`; feed both left and right panes from `FareNegotiationViewModel.uiState` (not static route data).
   - Preserve: Two-pane layout, counter-offer flow, matched navigation.
   - Verify: Left and right panes show consistent fare data.
3. `app/src/main/java/com/combustiblelemonlabs/farepay/screens/AdaptiveRideRequestScreen.kt`
   - Change: Remove nested `Scaffold`/`TopAppBar`; share phone content with a single top bar.
   - Preserve: Two-pane layout, form, navigation target.
   - Verify: One `TopAppBar` per destination.

## Scope

- Inherit: Phone variants (`DriverDashboardScreen`, `FareNegotiationScreen`, `RideRequestScreen`) already own their top bars.
- Verify: Tablet variants across all three adaptive screens.
- Exclude: `AdaptiveRoleSelectionScreen` (no nested Scaffold issue) and `AdaptiveRideStatusScreen` (covered by separate plan).

## Validation

- Product: No stacked app bars; tablet panes show consistent data.
- Interface: Tablet (840×600) viewports; rotation/fold config changes.
- System: No new component; no parallel pattern.
- Repository: `./gradlew testDebugUnitTest assembleDebug lintDebug` → BUILD SUCCESSFUL, 0 lint errors.

## Stop conditions

- Stop if adaptive screens are migrated to Navigation 3 Scenes before this plan is applied.

## Design documentation

- Update `AGENTS.md` layout section if the adaptive pattern changes materially.
