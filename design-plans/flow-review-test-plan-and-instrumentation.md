# FarePay flow review: testable tasks and instrumentation

Companion to [flow-review-map-and-action-matrix.md](file:///C:/Users/fkure/AndroidStudioProjects/FarePay/design-plans/flow-review-map-and-action-matrix.md).
Covers the top three gaps plus two quick follow-ons. Current behaviour is taken from the code:
ride creation 800 ms, fare accept 800 ms, driver match 600 ms (sequential, about 1.4 s on accept),
status load 800 ms, completion 800 ms. Repositories are in-memory singletons per process.

Test areas are currently empty (`app/src/test`, `app/src/androidTest`), so these are manual/QA tasks
with suggested automation notes, not existing tests.

## Testable tasks

### T1 — Rider request and acceptance (baseline)

- **Setup:** fresh install, no rides.
- **Steps:** RoleSelection → Rider → enter pickup, dropoff, fare → Post request → on the
  negotiation screen tap Accept fare.
- **Current result:** after about 1.4 s the screen shows Matched and navigates to RideStatus
  (Accepted) with a "ride matched" banner.
- **Desired:** same path, but the rider should see an explicit waiting state before the match and
  should not be able to accept a fare that no driver has responded to (see T2).
- **Pass:** ride exists as `PENDING` then `ACCEPTED`; status screen shows the agreed fare and the
  route; no dead or duplicate controls.
- **Automation note:** UI test on the two destinations; assert the ride record transitions and the
  final status. ViewModel test for `acceptFare` calling accept then match in order.

### T2 — Driver counter while the rider is waiting (two-party gap)

- **Setup:** two independent sessions sharing ride state (two devices/processes with a shared
  backend, or a debug dual-role harness that injects both roles into one store). The session role
  model in [role-session-model.md](file:///C:/Users/fkure/AndroidStudioProjects/FarePay/design-plans/role-session-model.md)
  deliberately does not support this with one role switch: switching to the driver would clear the
  rider's ride first.
- **Steps:** rider in session A requests; driver in session B opens the ride and submits a counter;
  rider observes the screen.
- **Current result:** not testable now. The app is one in-memory store per process with no second
  session or shared backend, and the destructive role switch would clear the ride before the driver
  could act. A driver counter in the same session also has no observer on the rider screen.
- **Desired:** rider sees "Waiting for driver" with a cancel action; driver accepts or counters;
  a counter appears on the rider screen without re-entry; rider can accept or counter again;
  cancelling removes the ride from the driver list.
- **Pass:** counter appears within a defined SLA (e.g. 2 s) of the driver action; both sessions show
  their own role; cancel clears both sides.
- **Automation note:** two-session harness or backend; not a role-switch UI test. Keep the current
  build as an explicit blocker, not a flake.

### T3 — Role and ownership on the status screen

- **Setup:** complete one ride as the rider; repeat with the driver view.
- **Steps:** reach RideStatus; read the title, driver card, and primary button; answer who starts
  and who completes the ride; tap the primary action.
- **Current result:** the same screen and actions for both roles. The normal path arrives as
  `ACCEPTED`, so the primary action is Start ride, then Complete ride; "Accept ride" only appears
  for a `PENDING` ride that the normal navigation does not produce.
- **Desired:** an explicit role cue ("You're the rider" / "You're the driver"), actions that match
  that role, and no dead primary action.
- **Pass:** a first-time user can state who starts and completes the ride without guessing; every
  visible primary action is reachable and meaningful for that role.
- **Automation note:** screenshot/semantic test per role; assert the primary button label and
  visibility by role.

### T4 — Live updates (driver dashboard and rider status)

- **Setup:** one session on DriverDashboard, another on RideStatus for the same ride (requires the
  shared store from T2; otherwise use a debug twin or backend).
- **Steps:** rider creates a request while the driver dashboard is open; driver starts the ride
  while the rider is on RideStatus.
- **Current result:** nothing changes automatically. The driver dashboard loads once and refreshes
  only on demand; RideStatus initializes once and does not collect the ride status flow. Pull
  refresh or re-entry is required.
- **Desired:** new pending request appears (or a clear new-request indicator) within 2 s; status
  stepper advances without re-entry; stale states are not shown after the underlying ride changes.
- **Pass:** both updates observed without re-entry; refresh still works; no duplicate rows.
- **Automation note:** inject a mutable repository/flow and collect in the screen/ViewModel; assert
  UI update after the underlying change.

### T5 — SOS delivery feedback (follow-on)

- **Steps:** reach RideStatus, tap SOS, confirm.
- **Current result:** dialog confirms, then a scoped local broadcast is sent with no registered
  receiver; no delivery feedback.
- **Desired:** the user gets a clear result — delivered to a contact/emergency channel, or queued
  with a visible pending state.
- **Pass:** after confirm, the user sees delivery or pending state; no silent no-op.

### T6 — History contents and persistence (follow-on)

- **Steps:** complete a ride, open RoleSelection → Trip history; then force-stop and reopen.
- **Current result:** entry appears with pickup, dropoff, fare, driver, rating, and local time;
  it disappears after restart because storage is in-memory; history is only reachable from
  RoleSelection.
- **Desired:** documented intent — either persistent per user or explicitly session-only — and a
  consistent entry that matches the completed ride.
- **Pass:** entry matches fare/driver/time; restart behaviour matches the stated intent.

### T7 — Role switch warns, cancels safely, and clears on confirm

- **Setup:** rider has an active ride (or at least a pending request/fare); optionally complete a
  ride first so history can be checked.
- **Steps:** return to the main menu → tap Driver → verify the warning appears before any change →
  choose Cancel/Go back → verify still rider, ride/fare intact → return to the main menu → tap
  Driver → confirm → verify rides/fares cleared and the driver screen is empty → check completed
  history is still present. Repeat with no ride data to verify an immediate switch with no dialog.
  Repeat switching while a request or accept is in flight.
- **Current result:** no switch warning or clear logic exists; Back only navigates.
- **Desired:** warning before any deletion; Cancel/Back (including system back) leaves role, screen,
  and data untouched; a confirmed switch clears rides/fares and switches; completed history remains;
  switching with nothing to clear is immediate; an in-flight operation cannot repopulate data after
  the clear.
- **Pass:** no repository write on cancel; after confirm the ride/negotiation stores are empty and
  the role changed; the history entry is still present; no ride reappears after an in-flight switch.
- **Automation note:** UI test for dialog semantics and role/screen state; repository assertions
  after cancel/confirm; coroutine test for in-flight cancellation or an epoch guard.

## Instrumentation events

No analytics dependency exists today. Propose a small `FarePayAnalytics` interface with a debug
`Log.d` implementation now and a backend adapter later, so event emission is not coupled to a
vendor. Emit from ViewModels/usecases (state changes), not composables, and keep a no-op path for
release until the sink is chosen.

Common properties: `screen`, `role` (`rider`/`driver`/`unknown`), `ride_id`, `fare` (decimal
string, never raw addresses or names), `timestamp_ms`, `app_version`. Use opaque ride IDs; do not
log pickup/dropoff text.

| Event | Trigger | Key properties |
|---|---|---|
| `screen_view` | Screen enters composition | `screen`, `entry_reason` (`action`/`back`/`cold`), `role` |
| `ride_request_submitted` | Post request tapped | `result` (`success`/`validation_error`/`failure`), `validation_reason`, `fare` |
| `negotiation_action` | Accept fare or submit counter, any role | `role`, `action` (`accept_fare`/`counter_offer`), `result`, `fare_after`, `matched` |
| `driver_ride_selected` | Driver taps a ride | `ride_id`, `ride_status_at_select`, `filter`, `sort` |
| `dashboard_refreshed` | Dashboard load/refresh | `trigger` (`initial`/`refresh`), `ride_count`, `result` |
| `ride_status_changed` | Observed ride status transition | `ride_id`, `from_status`, `to_status`, `source` (`user_action`/`other_screen`/`system`) |
| `ride_completed` | Completion succeeds | `ride_id`, `fare`, `history_write_result`, `elapsed_since_accept_ms` |
| `sos_triggered` | SOS confirmed | `ride_id`, `result` (`dialog_shown`/`broadcast_sent`/`delivery_confirmed`/`no_receiver`) |
| `history_viewed` | History screen composes | `entry_count` |
| `error` | Catch block or validation failure | `screen`, `operation`, `error_code` (no free-text PII) |

Funnel: `screen_view(role_selection)` → `ride_request_submitted` → `negotiation_action` →
`ride_status_changed` through requested/accepted/in_progress/completed → `ride_completed` →
`history_viewed`. Report drop-off and median dwell per step; the absence of `ride_status_changed`
events while a user is on RideStatus is itself evidence for T4.

Coverage:

| Gap | Task | Events that would show it |
|---|---|---|
| No two-party negotiation | T2 | `negotiation_action` by both roles on one `ride_id`; missing paired events today |
| Role/ownership unclear | T3 | `screen_view` with `role`; `negotiation_action` actor; `ride_status_changed.source` |
| No live updates | T4 | `dashboard_refreshed`; `ride_status_changed` absence while on screen; `driver_ride_selected` |

## Decisions before implementation

The role/session model is settled: one active user per session with an explicit role, shared
in-memory data, and a destructive switch from `RoleSelection` that warns, lets the user cancel, and
clears rides/fares on confirmation. Clear scope is confirmed: all ride/negotiation records clear,
completed trip history stays, and unsent drafts/fares clear. See
[role-session-model.md](file:///C:/Users/fkure/AndroidStudioProjects/FarePay/design-plans/role-session-model.md).
This makes `role` session-level; T2 needs two sessions and T7 covers the switch. Remaining:

1. Transport: debug `Log.d` only, or a real analytics sink? Add a backend or keep local?
2. Persistence: is in-memory history intentional for this build, or should it survive restart?
3. SLA for live updates (2 s proposed) and whether the rider should see a waiting state with
   cancel before any driver response.
4. In-flight operations: decided — block the switch until the current create/accept settles and
   disable the other-role action with "Finishing your request…". Do not cancel the operation or
   rely on an epoch guard.