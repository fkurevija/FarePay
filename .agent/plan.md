# Project Plan

An app like Uber called FarePay, where instead of the app setting the ride rate, the rider and driver negotiate the rate between them.

## Project Brief

# FarePay - Project Brief

## Features

1. **Ride Request** – Riders post trip details (pickup, dropoff) and propose a fare
2. **Fare Negotiation** – Drivers can accept or counter-offer the proposed rate
3. **Ride Matching** – Connects rider and driver once a fare is agreed upon
4. **Ride Status Tracking** – Displays ride state: requested, accepted, in progress, completed
5. **User Roles** – Rider and driver profile distinction

## High-Level Technical Stack

- **Kotlin** – Primary programming language
- **Jetpack Compose** – Declarative UI toolkit
- **Jetpack Navigation 3** – State-driven navigation between screens
- **Compose Material Adaptive** – Adaptive layouts for different screen sizes and form factors
- **Kotlin Coroutines** – Asynchronous and non-blocking operations
- **ViewModel** – UI state management and business logic

## Implementation Steps
**Total Duration:** 1h 30m 4s

### Task_1_NavigationAndRoleSelection: Set up Jetpack Navigation 3, app shell, and rider/driver role selection screen
- **Status:** COMPLETED
- **Updates:** Successfully implemented Jetpack Navigation 3, app shell, and rider/driver role selection screen. Build verified successful. Next: Task_2_RideRequestScreen.
- **Acceptance Criteria:**
  - project builds successfully
  - Navigation 3 configured with ride request, negotiation, and status screens
  - User role selection (rider vs driver) displays correctly
- **Duration:** 20m 36s

### Task_2_RideRequestScreen: Implement ride request screen where riders post pickup, dropoff, and proposed fare
- **Status:** COMPLETED
- **Updates:** Ride request screen implemented with ViewModel state management, Material3 UI, and navigation wired from role selection. Build successful. Next: Task_3_FareNegotiationAndMatching.
- **Acceptance Criteria:**
  - Ride request form with pickup/dropoff fields and fare input works
  - Ride request data saved to ViewModel state
  - Navigate from role selection to ride request screen
- **Duration:** 5m 27s

### Task_3_FareNegotiationAndMatching: Implement fare negotiation screen where drivers accept or counter-offer, and ride matching logic
- **Status:** COMPLETED
- **Updates:** Fare negotiation screen implemented with accept/counter-offer logic, ride matching on agreement, ViewModel state persistence. Build successful. Next: Task_4_RideStatusTracking.
- **Acceptance Criteria:**
  - Driver can accept or counter-offer proposed fare
  - Ride matching triggers when fare is agreed upon
  - Negotiation state persists across navigation
- **Duration:** 4m 36s

### Task_4_RideStatusTracking: Implement ride status tracking screen showing requested, accepted, in progress, completed states
- **Status:** COMPLETED
- **Updates:** Ride status tracking screen implemented with visual stepper, status transitions (requested → accepted → in progress → completed), and navigation from fare negotiation on match. Build successful. Next: Task_5_RunAndVerify.
- **Acceptance Criteria:**
  - Ride status displays current state correctly
  - Status transitions: requested → accepted → in progress → completed
  - Rider and driver can both view status
- **Duration:** 5m 31s

### Task_5_RunAndVerify: Build and verify the app - run checks for stability, crashes, and requirements alignment
- **Status:** COMPLETED
- **Updates:** Final verification complete. App is stable, all core features work, critical UI issues (text overlap, missing ride data) are resolved. Adaptive layout for tablets remains unresolved (one refinement loop already completed). Project is complete with noted limitation.
- **Acceptance Criteria:**
  - project builds successfully
  - make sure all existing tests pass
  - app does not crash
  - critic_agent verifies application stability and alignment with user requirements
  - report critical UI issues
- **Duration:** 7m 1s

### Task_6_ArchitecturalImprovements: Add Hilt DI, Repository layer, Domain/UseCase layer, SavedStateHandle, error handling, and cleanup dependencies
- **Status:** COMPLETED
- **Updates:** All architectural improvements implemented: Hilt DI, Repository layer, Domain/UseCase layer, SavedStateHandle, Adaptive layout for tablets, Unit tests. Build successful, all tests pass.
- **Acceptance Criteria:**
  - Hilt DI integrated across app modules
  - Repository layer implemented for data access
  - Domain/UseCase layer created for business logic
  - SavedStateHandle used for state persistence
  - Error handling implemented across layers
  - Unused dependencies cleaned up
  - project builds successfully
- **Duration:** 37m 23s

### Task_7_AddTestsAndVerify: Add comprehensive tests for repository, use cases, and ViewModels, then run final verification
- **Status:** COMPLETED
- **Updates:** All tests pass (15 tests across 6 test files). Build successful. Critic agent verified stability, no crashes, Hilt DI working, adaptive layout implemented, no critical UI issues. Project complete.
- **Acceptance Criteria:**
  - Comprehensive tests added for repository, use cases, and ViewModels
  - make sure all existing tests pass
  - build pass
  - app does not crash
  - critic_agent verifies application stability and alignment with user requirements
  - report critical UI issues
- **Duration:** 9m 30s

