# Fare negotiation scroll, duplicate title, status rendering, and currency parsing

Written against: 63aadc5 Complete ride negotiation flow with repositories, history, and adaptive layouts

## Implementation status

- Root `Column` scroll: **already present** — `FareNegotiationContent` uses `Modifier.verticalScroll(rememberScrollState())`. Verified against current code.
- Duplicate headline `Text`: **not present** — `FareNegotiationContent` has no headline `Text`; the `TopAppBar` in `FareNegotiationScreen` names the screen. Verified against current code.
- `NegotiationStatus` separation: **already present** — `Accepted` renders a neutral `CheckCircle` with primary tint (not error red); `Rejected` renders red only on actual exception. Verified against current code.
- Currency sanitization: **implemented in `5c0e7b4`** — `parseFare` now strips `$` and commas before `toDoubleOrNull()`, so `"$1,500.00"` parses to `1500.0`.

## Evidence chain

- Surface: `app/src/main/java/com/combustiblelemonlabs/farepay/screens/FareNegotiationScreen.kt#L82-L87` (root Column) and headline `Text`; `viewmodel/FareNegotiationViewModel.kt` status handling; `viewmodel/FareNegotiationViewModel.kt#L67` fare parsing.
- Problem: Root `Column` is not scrollable, clipping the counter-offer field and "Submit Counter Offer" button on small screens. A duplicate headline `Text(fare_negotiation_title)` repeats the app-bar title. `NegotiationStatus.Rejected` renders in red error color even when a counter-offer succeeded, making success look like failure. `proposedFare.toDoubleOrNull() ?: 0.0` does not strip a leading `$`, so `"$15.00"` parses to `0.0`; the preview itself passes `"$15.00"`.
- Design evidence: `FareNegotiationScreen.kt#L82-L87` root `Column` has no vertical scroll; `NegotiationStatus.Rejected` → red error text; `toDoubleOrNull()` without currency sanitization.
- Owner: `FareNegotiationScreen` + `FareNegotiationViewModel`.
- Scope and affected surfaces: `FareNegotiationScreen.kt`, `FareNegotiationViewModel.kt`, preview strings.
- Uncertainty: none.

## Design decision

1. Add `verticalScroll(rememberScrollState())` to the root `Column` — **already present, no change.**
2. Remove the duplicate headline `Text` — **not present, no change.**
3. Separate loading/error from `NegotiationStatus` — **already present** — `Accepted` shows neutral primary-tint CheckCircle; `Rejected` shows red only on exception. No change.
4. Sanitize currency before `toDoubleOrNull()` — **implemented in `5c0e7b4`** — `parseFare` strips `$` and commas.

## Reuse

- `rememberScrollState()` — standard Compose scrolling primitive.
- `Locale.US` — standard JDK locale for numeric parsing.
- Exemplar: `FareNegotiationScreen.kt#L82-L87`; `FareNegotiationViewModel.kt#L67` (fare parsing).

## Changes

No new source changes beyond commit `5c0e7b4`:
1. `app/src/main/java/com/combustiblelemonlabs/farepay/viewmodel/FareNegotiationViewModel.kt` (commit `5c0e7b4`)
   - `parseFare` now strips `$` and commas before `toDoubleOrNull()`.
   - Verified: `assembleDebug`, `testDebugUnitTest`, `lintDebug` all BUILD SUCCESSFUL.

Other items (scroll, duplicate title, status rendering) were already present in the codebase and required no changes.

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
