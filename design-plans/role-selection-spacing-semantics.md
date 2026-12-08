# Role selection spacing and button semantics

Written against: 63aadc5 Complete ride negotiation flow with repositories, history, and adaptive layouts

## Evidence chain

- Surface: `app/src/main/java/com/combustiblelemonlabs/farepay/screens/RoleSelectionScreen.kt#L65-L94`
- Problem: The `Trip History` card sits flush against the Rider/Driver role row with no vertical separation; role choice cards rely on `.semantics { role = Role.Button }.clickable` without a visible focus indicator convention.
- Design evidence: `RoleSelectionScreen.kt#L65-L94` shows a `Column` containing the role row and history card with no `Arrangement.spacedBy` between them.
- Owner: `RoleSelectionScreen`
- Scope and affected surfaces: `RoleSelectionScreen.kt` only.
- Uncertainty: none.

## Design decision

Add `Arrangement.spacedBy(16.dp)` to the parent `Column` so the history card is visually separated from the role row. Confirm `role = Role.Button` is applied to all role choice cards and add `contentDescription` to any icon-only role cards. No new tokens or components.

## Reuse

- `Role.Box` semantics pattern already used in the screen.
- Exemplar: `RoleSelectionScreen.kt#L65-L94` (existing role cards).

## Changes

1. `app/src/main/java/com/combustiblelemonlabs/farepay/screens/RoleSelectionScreen.kt`
   - Change: Add `verticalArrangement = Arrangement.spacedBy(16.dp)` to the parent `Column` that holds the role row and history card; add `contentDescription` to icon-only cards.
   - Preserve: Rider/Driver/TripHistory card identities, colors, and navigation targets.
   - Verify: The history card no longer touches the role row edge-to-edge; screen readers announce each role card as a button.

## Scope

- Inherit: `RoleSelectionScreen` consumers (MainActivity navigation).
- Verify: `RoleSelectionScreen` only.
- Exclude: Other screens.

## Validation

- Product: Rider/Driver/TripHistory cards are visually separated and keyboard-navigable.
- Interface: Phone and tablet viewports; screen reader traversal of role cards.
- System: No new component introduced; no parallel pattern.
- Repository: `./gradlew testDebugUnitTest assembleDebug lintDebug` → BUILD SUCCESSFUL, 0 lint errors.

## Stop conditions

- Stop if spacing value conflicts with a documented design token or if `RoleSelectionScreen` ownership moves.

## Design documentation

- None required; this is a local spacing/semantics correction.
