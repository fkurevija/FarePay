# Single Scaffold/TopAppBar per destination and shared ViewModel state across tablet panes

Written against: 63aadc5 Complete ride negotiation flow with repositories, history, and adaptive layouts

## Implementation status

- Nested `Scaffold`/`TopAppBar`: **not present** — each tablet variant (`AdaptiveDriverDashboardTablet`, `AdaptiveFareNegotiationTablet`, `AdaptiveRideRequestTablet`) has exactly one `Scaffold` with one `TopAppBar` spanning both panes. Phone content composables (`DriverDashboardContent`, `FareNegotiationContent`, `RideRequestContent`) are called without their own `Scaffold`. Verified against current code.
- Shared ViewModel state across panes: **present** — `AdaptiveFareNegotiationTablet` feeds both left pane (`uiState.pickup`/`dropoff`/`proposedFare`) and right pane (`FareNegotiationContent(uiState)`) from `viewModel.uiState`. `AdaptiveDriverDashboardTablet` and `AdaptiveRideRequestTablet` feed the left pane from `uiState`; the right pane is a static info card (hint text only, no divergent data). Verified against current code.

## Evidence chain

- Surface: `app/src/main/java/com/combustiblelemonlabs/farepay/screens/AdaptiveDriverDashboardScreen.kt#L68-L145`, `AdaptiveFareNegotiationScreen.kt#L60-L135`, `AdaptiveRideRequestScreen.kt#L80-L149`.
- Problem: Each tablet variant nests a second `Scaffold` + `TopAppBar` around content that already has its own `Scaffold`/`TopAppBar` on phone, producing stacked app bars. In `AdaptiveFareNegotiationTablet`, the left pane reads static `fareNegotiationRoute` data while the right pane reads `FareNegotiationViewModel` state, so panes can diverge.
- Design evidence: `Adaptive*Tablet` composables each declare `Scaffold(topBar = { TopAppBar(...) })`; left pane uses route data, right pane uses ViewModel `uiState`.
- Owner: `Adaptive*` screen files.
- Scope and affected surfaces: `AdaptiveDriverDashboardScreen.kt`, `AdaptiveFareNegotiationScreen.kt`, `AdaptiveRideRequestScreen.kt` (tablet variants only).
- Uncertainty: none.

## Design decision

1. Single `Scaffold`/`TopAppBar` per destination — **no action needed** — tablet variants already use a single `Scaffold` with one `TopAppBar`; phone content composables carry no `Scaffold` of their own.
2. Feed both tablet panes from `ViewModel.uiState` — **present** — `AdaptiveFareNegotiationTablet` shares `uiState` across both panes; driver dashboard and ride request right panes are static info cards with no divergent data source.

## Reuse

- `Scaffold` + `TopAppBar` — existing Material 3 pattern in `MainActivity` and phone screens.
- ViewModel `uiState` — existing state flow pattern.
- Exemplar: `AdaptiveFareNegotiationScreen.kt` (tablet variant with divergent state sources).

## Changes

No source changes required — verified against current code:
- `AdaptiveDriverDashboardTablet.kt`, `AdaptiveFareNegotiationTablet.kt`, `AdaptiveRideRequestTablet.kt` each have one `Scaffold` + one `TopAppBar` (no nesting).
- `AdaptiveFareNegotiationTablet` feeds both panes from `viewModel.uiState`.
- `AdaptiveDriverDashboardTablet` and `AdaptiveRideRequestTablet` feed the left pane from `uiState`; right pane is a static info card.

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
