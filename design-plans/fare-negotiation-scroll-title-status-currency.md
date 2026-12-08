# Fare negotiation scroll, duplicate title, status rendering, and currency parsing

Written against: 63aadc5 Complete ride negotiation flow with repositories, history, and adaptive layouts

## Evidence chain

- Surface: `app/src/main/java/com/combustiblelemonlabs/farepay/screens/FareNegotiationScreen.kt#L82-L87` (root Column) and headline `Text`; `viewmodel/FareNegotiationViewModel.kt` status handling; `viewmodel/FareNegotiationViewModel.kt#L67` fare parsing.
- Problem: Root `Column` is not scrollable, clipping the counter-offer field and "Submit Counter Offer" button on small screens. A duplicate headline `Text(fare_negotiation_title)` repeats the app-bar title. `NegotiationStatus.Rejected` renders in red error color even when a counter-offer succeeded, making success look like failure. `proposedFare.toDoubleOrNull() ?: 0.0` does not strip a leading `$`, so `"$15.00"` parses to `0.0`; the preview itself passes `"$15.00"`.
- Design evidence: `FareNegotiationScreen.kt#L82-L87` root `Column` has no vertical scroll; `NegotiationStatus.Rejected` → red error text; `toDoubleOrNull()` without currency sanitization.
- Owner: `FareNegotiationScreen` + `FareNegotiationViewModel`.
- Scope and affected surfaces: `FareNegotiationScreen.kt`, `FareNegotiationViewModel.kt`, preview strings.
- Uncertainty: none.

## Design decision

1. Add `verticalScroll(rememberScrollState())` to the root `Column`.
2. Remove the duplicate headline `Text` (app bar names the screen).
3. Separate loading/error from `NegotiationStatus`: show a neutral success state for accepted counter-offers and red only on actual exception.
4. Sanitize currency (strip `$`/comma, use `Locale.US`) before `toDoubleOrNull()`; standardize preview fare strings.

## Reuse

- `rememberScrollState()` — standard Compose scrolling primitive.
- `Locale.US` — standard JDK locale for numeric parsing.
- Exemplar: `FareNegotiationScreen.kt#L82-L87`; `FareNegotiationViewModel.kt#L67` (fare parsing).

## Changes

1. `app/src/main/java/com/combustiblelemonlabs/farepay/screens/FareNegotiationScreen.kt`
   - Change: Add `Modifier.verticalScroll(rememberScrollState())` to root `Column`; remove duplicate headline `Text`; render accepted counter-offer as neutral/success, red only on exception.
   - Preserve: Counter-offer field, submit button, matched navigation to `RideStatusRoute`.
   - Verify: Actions reachable on small phones; single title; success not colored red.
2. `app/src/main/java/com/combustiblelemonlabs/farepay/viewmodel/FareNegotiationViewModel.kt`
   - Change: Sanitize currency before `toDoubleOrNull()`; do not set `NegotiationStatus.Rejected` on successful counter-offer submission.
   - Preserve: Negotiation flow, `acceptFare`, `matchRide` behavior.
   - Verify: `"$15.00"` parses to `15.0`; accepted counter-offer reports success state.
3. `app/src/main/java/com/combustiblelemonlabs/farepay/screens/FareNegotiationScreen.kt` preview
   - Change: Standardize preview fare string to `"15.00"`.

## Scope

- Inherit: `AdaptiveFareNegotiationScreen` (shares `FareNegotiationScreen` content on phone).
- Verify: `FareNegotiationScreen.kt`, `FareNegotiationViewModel.kt`.
- Exclude: Tablet left pane static route data (separate plan).

## Validation

- Product: Fare negotiation fully scrollable; single title; successful counter-offer shows success, not error; `$`-prefixed fares parse correctly.
- Interface: Small phone, soft-keyboard-open; counter-offer submit success and failure paths.
- System: No new component; no parallel pattern.
- Repository: `./gradlew testDebugUnitTest assembleDebug lintDebug` → BUILD SUCCESSFUL, 0 lint errors; `FareNegotiationViewModelTest` covers `adjustCounterOffer`, `acceptFare`, `submitCounterOffer`.

## Stop conditions

- Stop if `FareNegotiationScreen` is refactored into shared `FareNegotiationContent` before this plan is applied.

## Design documentation

- Record currency parsing convention (strip `$`, `Locale.US`) in `AGENTS.md` stack section if not already present.
