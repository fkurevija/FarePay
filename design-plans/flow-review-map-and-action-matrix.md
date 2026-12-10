# FarePay flow review: map and action matrix

Written against the working tree at the start of this review (`master`, `c32dccc`). Scope: the five
destinations in `FarePayNavHost`, both phone and adaptive/tablet variants, backed by the in-memory
repositories. No backend, so "network failure" means the simulated delay or an exception in the
repository.

## 1. Flow map

```
RoleSelection (start destination)
├─ Rider ──► RideRequest ──valid──► FareNegotiation ──accept + match──► RideStatus ──► Completed (terminal)
│              ▲                      ▲  │
│              │                      │  └─ counter ── stays Pending, no driver reply simulated
│              └─ back ───────────────┘
│
├─ Driver ──► DriverDashboard ──select ride──► FareNegotiation ──accept + match──► RideStatus
│
└─ Trip history ──► RideHistory ──back──► RoleSelection
```

Notes the diagram compresses:

- `FareNegotiation` has two entry points: the rider after creating a request, and the driver after
  selecting a ride. Same screen, but actions are gated by the session role: a driver can accept or
  counter a pending request; a rider sees a waiting state. On a counter-offer, only the side that
  did not submit it can accept or counter.
- `RideStatus` has two entry points: rider after a match, driver after accept + match. Same screen,
  but actions are gated by the session role: the driver starts/completes, while the rider can
  cancel before start and otherwise sees status only.
- `RideHistory` is reachable only from `RoleSelection`. It is not reachable from an active ride, and
  `RideStatus` has no way to add a ride to history without completing it.
- `RideStatus` at `Completed` has no primary "done"/"finish" action; the user stays there until Back.
- Every transition is a plain `navigate` with no `popUpTo`, so the stack is linear and accumulates:
  `RoleSelection → RideRequest → FareNegotiation → RideStatus`. Back from `RideStatus` returns to
  `FareNegotiation`, not to role selection.

## 2. Action matrix

| Screen | Action | From → To | Effect / state written | Failure / edge | Back or exit |
|---|---|---|---|---|---|
| RoleSelection | Choose Rider | → RideRequest | None | None | Back leaves app |
| RoleSelection | Choose Driver | → DriverDashboard | None | None | Back leaves app |
| RoleSelection | Choose Trip history | → RideHistory | None | None | Back → RoleSelection |
| RideRequest | Edit pickup/dropoff | local | Updates field, clears error, debounced autocomplete (300 ms) | Autocomplete failure is silent: suggestions empty, no error | n/a |
| RideRequest | Pick a suggestion | local | Fills field, clears suggestions | None | n/a |
| RideRequest | Tap Post request (valid) | → FareNegotiation | Creates ride `PENDING` (800 ms), navigates with route, clears one-shot trigger | Navigation only after success | Back → RideRequest, form retained |
| RideRequest | Tap Post request (invalid/failed) | stays | Inline error; no ride created | Empty pickup/dropoff; fare not > 0; repository failure | n/a |
| FareNegotiation | Edit counter / use +/- chips | local | Updates counter text only | Chips coerce to ≥ 0 | n/a |
| FareNegotiation | Tap Accept fare | → RideStatus | Accept fare (800 ms) then match (600 ms); ride `ACCEPTED`, negotiation `MATCHED`; navigates with agreed fare; banner | Error resets to Pending with message; no retry while loading | Back → FareNegotiation (matched screen remains) |
| FareNegotiation | Tap Submit counter | stays Pending | Ride `COUNTER_OFFERED` with counter (800 ms); UI stays Pending, counter cleared | Empty/invalid counter shows inline error | Back → FareNegotiation; ride stays `COUNTER_OFFERED` |
| FareNegotiation | Rejected state / Try again | unreachable | UI exists for `Rejected`, but no ViewModel path sets it | — | — |
| RideStatus | Enter screen | local + fetch | Fetches ride (800 ms) and driver profile; maps ride status; shows sample driver | Unknown ride status keeps current state; missing ride/driver falls back to route values | n/a |
| RideStatus | Tap Accept ride (only if Requested) | stays | Sets `ACCEPTED` | Failure reverts to Requested with error | Back → FareNegotiation |
| RideStatus | Tap Start ride (only if Accepted) | stays | Sets `IN_PROGRESS` | Failure reverts to Accepted with error | Back → FareNegotiation |
| RideStatus | Tap Complete ride (only if InProgress) | stays (terminal) | Sets `COMPLETED`, then appends `RideHistory` (800 ms) | If the history append fails after the status write, the ride is completed but the UI reverts to InProgress and shows an error; next entry reads Completed with no history row | Back → FareNegotiation |
| RideStatus | Share | stays | Opens Android share sheet with trip text | None | n/a |
| RideStatus | SOS | stays | Shows confirmation, then sends a local broadcast | No receiver is registered, so the broadcast has no observable effect | Dialog dismiss |
| DriverDashboard | Pull-to-refresh / refresh icon | stays | Reloads all rides | Error state with retry | Back → RoleSelection |
| DriverDashboard | Filter / sort | stays | Local filter/sort over loaded rides | None | n/a |
| DriverDashboard | Select a ride | → FareNegotiation | Opens that ride's details for the driver view | None | Back → DriverDashboard |
| DriverDashboard | Empty / error | stays | Empty message or error + retry | No automatic refresh when a new request arrives | n/a |
| RideHistory | View list | stays | Renders completed rides | Empty state | Back → RoleSelection |

## 3. What this exposes

These are observations from the code, not claims about user behavior.

1. **There is no two-party negotiation.** Accepting a fare immediately matches a driver, so the rider
   never waits for a driver response. The driver can open the same ride and submit a counter, but the
   rider's screen is not observing the ride/negotiation state, so that counter has no visible effect
   on the rider. The central "driver accepts or counters" action has no feedback path.
2. **Role and ownership are not modeled.** The same `RideStatus` screen is used by both roles and
   offers Start/Complete actions. The normal rider path arrives as `ACCEPTED`, so the "Accept ride"
   button is not shown; that button only appears for a `PENDING` ride, which the normal navigation
   does not produce. It is unclear who is meant to start and complete the ride.
3. **No live updates.** `DriverDashboardViewModel` loads once and only refreshes on demand;
   `RideStatusViewModel` initializes once and does not collect the ride status flow. A new request
   or a status change made elsewhere is invisible until the user goes back and re-enters.
4. **SOS is a no-op in practice.** `sendSosBroadcast` sends a scoped local broadcast, but the
   manifest declares no receiver for `com.combustiblelemonlabs.farepay.SOS_ALERT`.
5. **History and status are written separately.** Completion updates the ride to `COMPLETED` and then
   appends to history. If the append fails after the status write, the ride is completed but missing
   from history, while the screen reverts to InProgress with an error. There is also no transactional
   boundary across the two repositories.
6. **History is in-memory, shared, and off the active flow.** It is lost on restart, has no user
   identity, and can only be reached from RoleSelection. Completed rides never offer a detail view
   or a way back into the trip.

## 4. Questions this raises for the product owner

- Who starts and completes the ride: driver, rider, or both? Should the status screen change by role?
- Should a rider be able to cancel a pending request, and should cancelling remove it from the
  driver dashboard?
- Should the rider's negotiation screen wait for a driver accept/counter, and what does the driver
  see while waiting?
- Should history be reachable from an active trip (e.g. a "finished rides" entry), and should it
  persist across restarts?
- Is SOS intended to be a local alert only, or should it reach a contact/emergency channel? If the
  latter, the current broadcast needs a receiver and a real delivery path.

## 5. Suggested next pass

Walk the matrix with 3–5 people using real scenarios, and mark every transition where they hesitate
or guess the next action. Priority tasks: (a) request a ride and follow it through acceptance,
start, and completion; (b) driver finds the request and accepts it while the rider is waiting; (c)
rider counters and the driver responds. Then instrument one event per row and compare drop-off and
hesitation against the matrix.