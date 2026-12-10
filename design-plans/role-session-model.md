# Role and session model

Status: decided (clear scope, in-flight blocking, start/complete rule); implementation in progress.
Date: 2026-12-09.

## Decision

One active user per app session, with an explicit role (`RIDER` or `DRIVER`). Data is shared and
in-memory for the prototype. There is no login, no account, and no cross-device sync. The role is
selected on `RoleSelection` (the main menu) and switched from there; a user is never both roles at
once. Switching roles is destructive: it clears rides and fares after an explicit warning, and
Cancel/Back preserves everything. Completed trip history is kept.

This is a session/role model for a two-role prototype, not a marketplace architecture. It makes the
current single-process, in-memory app usable as a two-role demo without pretending to be concurrent.

## Session rules

- **Session scope:** process lifetime. It survives navigation and configuration change, and is lost
  on process death or force-stop. That matches the in-memory repositories.
- **Session state:** the active role. Ride and negotiation data live in the repositories; the main
  menu derives whether a switch is destructive from that state rather than keeping a separate flag
  that can drift.
- **No persistent last role.** Each launch starts at `RoleSelection` so the user consciously picks
  a side; a remembered role would silently put a rider on a driver screen after restart.
- **Role switch:** the user returns to the main menu (`RoleSelection`) and picks the other role.
  This is strictly sequential, never simultaneous. Before anything is cleared, show a confirmation:
  "Switch role? Your current rides and fares will be cleared. Completed trip history is kept."
  The safe action is Cancel/Go back, which leaves the current role, screen, and data untouched.
  The destructive action clears the ride/negotiation data and then switches. If there is no ride or
  negotiation data to clear, the switch is immediate. System back dismisses the dialog without
  clearing.
- **Nothing to clear:** with an empty ride/negotiation store, the switch happens immediately and
  `RoleSelection` is just Rider / Driver / Trips.

## Proposed capabilities

| | Rider | Driver |
|---|---|---|
| New request | Create | — |
| Open requests | — | View pending/counter-offered requests |
| Active ride | View negotiation, accept/counter, cancel before driver acceptance (proposed) | Accept/counter, start, complete |
| Completed | Receipt / trip history | Receipt / trip history |
| Trips | View | View |

Only the active role's actions are enabled. The other side is described as a person/role, not as a
control: when acting as rider, driver actions are not shown; when acting as driver, rider actions
are not shown. This is what removes the current ambiguity on `RideStatus`.

**Start/complete rule (decided):** the driver starts and completes the ride; the rider can cancel
before start and sees the status/receipt after. The action belongs to one role; the other role sees
status only.

## Data and code implications

- Add a session-scoped `SessionRole` (enum) and a small session holder with `role` and
  `activeRideId`, injected into the screens/ViewModels that need the role. Session scope, not
  application scope, so it dies with the process and matches the repositories.
- Do not put the active session role on the ride. A ride has a rider side and a driver side
  conceptually; the session decides which side is actionable. If identity is added later,
  `riderId`/`driverId` fields (already present in `NegotiationState`, empty/default today) become
  real. `RideRequest.counterOfferedBy` is the narrow exception: it records only which role
  submitted the latest counter, so the countering side cannot re-act on the same offer.
- Gate actions on the session role in the screen/ViewModel, not by hiding whole screens, so the
  status layout stays stable across roles.
- Add explicit clear operations (for example `clearRides()` and `clearNegotiations()`, or a
  `ClearSessionDataUseCase`) and call them only after confirmation. Cancel must not touch the
  repositories.
- Treat any ride or negotiation record as dirty, including completed ride records still sitting in
  the ride repository; the dialog copy should say completed trip history is kept. If the store is
  empty, skip the dialog.
- In-flight operations: block the switch until the current create/accept settles and disable the
  other-role action with a "Finishing your request…" state. Do not cancel the operation or rely on
  an epoch guard. Verify no ride reappears after a switch during a request or accept.
- History stays shared for now. With one session it is the user's trip log; per-user scoping waits
  for identities.

## Consequences

**Gets**

- A clean slate per role, with no cross-role leakage of rides or fares.
- A warning before accidental data loss, and a safe way back that changes nothing.
- Role cues and action gating answer T3 directly.
- One explicit place (`RoleSelection`) owns role changes, so navigation and state stay coherent.

**Does not get**

- Sequential handoff of an active ride: switching to the other role discards it. That is the
  intended trade-off, not a bug to preserve around.
- True concurrency: two devices or two real users still will not share the in-memory store, and
  there is no push. T4 requires in-screen observation of shared state; role switching is not a
  substitute for live updates.
- Accounts, persistence, or per-user history.
- A production two-sided marketplace. If that becomes the goal, migrate to authenticated sessions
  and a shared backend; treat this model as a prototype scaffold.

## Rejected alternatives

- **Preserve the active ride across a role switch:** that would let one session act as both sides
  on the same trip, which is the simultaneous-role behavior being ruled out.
- **True concurrent two-user sessions now:** requires auth, a backend, and real-time delivery.
  Disproportionate to the current app and would dominate the prototype.
- **Role baked into each route/flow:** screens drift, there is no switch, and an active ride can
  be stranded. Current ambiguity is the result of a weaker version of this.
- **No role at all:** one screen serves both, which is the present defect.

## Impact on the review plan

- T2 cannot use a role switch: switching to the driver would clear the rider's ride first. It needs
  two independent sessions with shared state, or a debug dual-role harness, and is blocked until
  then. Add a true concurrency test only when a shared backend exists.
- T7 covers the warning, Cancel/Back, confirmed clear, empty-switch, and in-flight edges.
- T3 asserts a role cue and role-gated actions from the session role.
- T4 is unchanged: live updates still need observation, not switching.