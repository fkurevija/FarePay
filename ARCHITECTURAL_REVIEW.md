# FarePay Android App — Architectural Review

**Project:** FarePay  
**Package:** `com.combustiblelemonlabs.farepay`  
**Root:** `C:/Users/fkure/AndroidStudioProjects/FarePay`  
**Language:** Kotlin  
**UI Framework:** Jetpack Compose (Material 3)  
**Navigation:** Jetpack Navigation 3  

---

## 1. File-by-File Analysis

### 1.1 MainActivity.kt

**File Path:** `app/src/main/java/com/combustiblelemonlabs/farepay/MainActivity.kt`  
**Size:** 145 lines

**Purpose/Responsibility:**
- App entry point and shell
- Sets up Edge-to-Edge display via `enableEdgeToEdge()`
- Hosts the `FarePayNavHost()` Compose navigation graph
- Provides the `FarePayTheme` wrapper
- Contains `@Preview` composables for phone and tablet

**Key Classes/Functions:**
- `MainActivity : ComponentActivity` — Activity subclass
- `FarePayNavHost()` — Composable navigation graph using Navigation 3 `NavHost`
- `MainActivityPreviewPhone()` / `MainActivityPreviewTablet()` — Previews

**Dependencies on Other Files:**
- `FarePayTheme` (Theme.kt)
- `RoleSelectionRoute`, `RideRequestRoute`, `FareNegotiationRoute`, `RideStatusRoute` (AppRoutes.kt)
- `RoleSelectionScreen`, `RideRequestScreen`, `FareNegotiationScreen`, `RideStatusScreen` (screens/)
- `RideRequestViewModel` (viewmodel/)

**Notes:**
- Uses Navigation 3 (correct per project requirements)
- Uses `Scaffold` with `TopAppBar` (standard Material 3)
- `enableEdgeToEdge()` is called (aligns with edge-to-edge requirement)
- TopAppBar uses `surface` color for container (not dynamic/primary)

---

### 1.2 navigation/AppRoutes.kt

**File Path:** `app/src/main/java/com/combustiblelemonlabs/farepay/navigation/AppRoutes.kt`  
**Size:** 27 lines

**Purpose/Responsibility:**
- Defines all navigation routes using Navigation 3's `@Serializable` annotation
- Routes are data classes/objects that carry type-safe arguments between screens

**Key Classes:**
- `RoleSelectionRoute` — `@Serializable object` (no arguments)
- `RideRequestRoute` — `@Serializable object` (no arguments)
- `FareNegotiationRoute` — `@Serializable data class` with `pickup`, `dropoff`, `proposedFare`
- `RideStatusRoute` — `@Serializable data class` with `pickup`, `dropoff`, `agreedFare`, `driverName`, `driverRating`, `vehicleInfo`

**Dependencies:** `kotlinx.serialization.Serializable`

**Notes:**
- Correctly uses Navigation 3 type-safe routes (not string-based Nav 2 routes)
- Data classes carry ride data through the navigation stack
- Default values provided for optional fields

---

### 1.3 screens/RoleSelectionScreen.kt

**File Path:** `app/src/main/java/com/combustiblelemonlabs/farepay/screens/RoleSelectionScreen.kt`  
**Size:** 123 lines

**Purpose/Responsibility:**
- Entry screen where user selects Rider or Driver role
- Presents two option cards side-by-side
- Calls navigation callbacks on selection

**Key Classes/Functions:**
- `RoleSelectionScreen()` — Main composable with `onRiderSelected` and `onDriverSelected` callbacks
- `RoleOptionCard()` — Private reusable card component for role options

**Dependencies:**
- `FarePayTheme` (Theme.kt)
- String resources (strings.xml)

**Notes:**
- Stateless screen — receives callbacks from NavHost
- Uses Material 3 `Card`, `Scaffold`, `TopAppBar`
- Includes `@Preview`

---

### 1.4 screens/RideRequestScreen.kt

**File Path:** `app/src/main/java/com/combustiblelemonlabs/farepay/screens/RideRequestScreen.kt`  
**Size:** 172 lines

**Purpose/Responsibility:**
- Rider inputs pickup, dropoff, and proposed fare
- Validates input and posts ride request
- Navigates to FareNegotiationRoute on submission

**Key Classes/Functions:**
- `RideRequestScreen()` — Main composable with `onRideRequested` callback
- Uses `RideRequestViewModel` via `viewModel()`
- Collects `RideRequestState` via `collectAsState()`

**Dependencies:**
- `RideRequestViewModel`, `RideRequestState` (viewmodel/)
- `FareNegotiationRoute` (navigation/)
- `FarePayTheme` (Theme.kt)
- Material Icons (Place, Directions, AttachMoney)

**Notes:**
- Screen-level ViewModel obtained via `viewModel()` (scoped to NavBackStack)
- Button enables only when all fields are non-empty
- Shows `CircularProgressIndicator` during loading
- Error text displayed when `uiState.error != null`

---

### 1.5 screens/FareNegotiationScreen.kt

**File Path:** `app/src/main/java/com/combustiblelemonlabs/farepay/screens/FareNegotiationScreen.kt`  
**Size:** 307 lines

**Purpose/Responsibility:**
- Displays ride details (pickup, dropoff, proposed fare)
- Allows driver to accept fare or submit counter-offer
- Shows negotiation status (Pending, Accepted, Rejected, Matched)
- Navigates to RideStatusRoute when matched

**Key Classes/Functions:**
- `FareNegotiationScreen()` — Main composable with `fareNegotiationRoute` and `onMatched` callback
- Uses `FareNegotiationViewModel` via `viewModel()`
- `LaunchedEffect` for route changes and status transitions

**Dependencies:**
- `FareNegotiationViewModel`, `NegotiationState`, `NegotiationStatus` (viewmodel/)
- `FareNegotiationRoute` (navigation/)
- `FarePayTheme` (Theme.kt)
- Material Icons (AttachMoney, CheckCircle)

**Notes:**
- `LaunchedEffect(uiState.negotiationStatus)` triggers `onMatched()` when status becomes `Matched`
- `counterOfferText` is local `remember { mutableStateOf("") }` — not in ViewModel
- Status-specific UI via `when` on `NegotiationStatus`

---

### 1.6 screens/RideStatusScreen.kt

**File Path:** `app/src/main/java/com/combustiblelemonlabs/farepay/screens/RideStatusScreen.kt`  
**Size:** 444 lines

**Purpose/Responsibility:**
- Displays ride progress through status lifecycle (Requested → Accepted → InProgress → Completed)
- Shows ride details, driver info, vehicle info
- Status-specific action buttons (Accept Ride, Start Ride, Complete Ride)
- Includes visual stepper timeline and status message component

**Key Classes/Functions:**
- `RideStatusScreen()` — Main composable with ride parameters
- `RideStatusStepper()` — Visual progress indicator sub-component
- `StatusMessage()` — Status-specific message sub-component
- Uses `RideStatusViewModel` via `viewModel()`

**Dependencies:**
- `RideStatusViewModel`, `RideStatusState`, `RideStatus` (viewmodel/)
- `FarePayTheme` (Theme.kt)
- Material Icons (Route, CheckCircle, DirectionsCar, Person)

**Notes:**
- `LaunchedEffect` initializes ViewModel when route params change
- Status transitions driven by ViewModel methods (`acceptRide()`, `startRide()`, `completeRide()`)
- Comprehensive preview coverage (Requested and Completed states)

---

### 1.7 viewmodel/RideRequestViewModel.kt

**File Path:** `app/src/main/java/com/combustiblelemonlabs/farepay/viewmodel/RideRequestViewModel.kt`  
**Size:** 53 lines

**Purpose/Responsibility:**
- Manages UI state for ride request form
- Holds pickup, dropoff, proposed fare, loading state, error

**Key Classes:**
- `RideRequestState` — data class with UI state fields
- `RideRequestViewModel : ViewModel` — exposes `uiState: StateFlow<RideRequestState>`

**Key Functions:**
- `updatePickup()`, `updateDropoff()`, `updateProposedFare()` — field updaters
- `postRideRequest()` — simulates network call with `delay(1000L)`

**Dependencies:** `androidx.lifecycle.ViewModel`, `kotlinx.coroutines.flow.*`

**Notes:**
- Uses `MutableStateFlow` → `StateFlow` pattern (standard for Compose)
- Simulated network delay (no real repository/data layer)

---

### 1.8 viewmodel/FareNegotiationViewModel.kt

**File Path:** `app/src/main/java/com/combustiblelemonlabs/farepay/viewmodel/FareNegotiationViewModel.kt`  
**Size:** 83 lines

**Purpose/Responsibility:**
- Manages fare negotiation state machine
- Tracks ride details, counter-offer, negotiation status, loading

**Key Classes:**
- `NegotiationState` — data class with negotiation UI state
- `NegotiationStatus` — enum: Pending, Accepted, Rejected, Matched
- `FareNegotiationViewModel : ViewModel` — exposes `uiState: StateFlow<NegotiationState>`

**Key Functions:**
- `updateRideDetails()` — set ride info from route
- `acceptFare()` — transitions to Accepted, then simulates match
- `updateCounterOffer()` — local text update
- `submitCounterOffer()` — transitions to Rejected
- `negotiateRideMatch()` — private coroutine, simulates matching delay
- `resetNegotiation()` — resets to initial state

**Dependencies:** `androidx.lifecycle.ViewModel`, `kotlinx.coroutines.flow.*`

**Notes:**
- Business logic (match simulation) lives in ViewModel (not ideal — should be in repository/use case)
- Counter-offer text is duplicated in both Compose local state AND ViewModel state

---

### 1.9 viewmodel/RideStatusViewModel.kt

**File Path:** `app/src/main/java/com/combustiblelemonlabs/farepay/viewmodel/RideStatusViewModel.kt`  
**Size:** 75 lines

**Purpose/Responsibility:**
- Manages ride status lifecycle state machine
- Tracks current status, ride details, driver info, vehicle info

**Key Classes:**
- `RideStatusState` — data class with ride status UI state
- `RideStatus` — enum: Requested, Accepted, InProgress, Completed
- `RideStatusViewModel : ViewModel` — exposes `uiState: StateFlow<RideStatusState>`

**Key Functions:**
- `initializeRide()` — set initial ride data
- `acceptRide()`, `startRide()`, `completeRide()` — guarded status transitions
- `resetRide()` — reset to initial

**Dependencies:** `androidx.lifecycle.ViewModel`, `kotlinx.coroutines.flow.*`

**Notes:**
- Clean state machine with guard clauses preventing invalid transitions
- No async operations (purely synchronous state updates)

---

### 1.10 ui/theme/Theme.kt

**File Path:** `app/src/main/java/com/combustiblelemonlabs/farepay/ui/theme/Theme.kt`  
**Size:** 58 lines

**Purpose/Responsibility:**
- Compose Material 3 theme entry point
- Supports dynamic color (Android 12+) with static fallbacks

**Key Functions:**
- `FarePayTheme()` — theme composable with `darkTheme`, `dynamicColor`, `content` params

**Dependencies:** `FarePayTheme` uses `DarkColorScheme`, `LightColorScheme` from Color.kt, `Typography` from Type.kt

**Notes:**
- Dynamic color implementation is correct (`dynamicLightColorScheme` / `dynamicDarkColorScheme`)
- Fallback static schemes defined for pre-Android 12 devices
- Hardcoded hex colors in Color.kt (violates "never hardcode hex" guideline, but acceptable as fallback)

---

### 1.11 ui/theme/Color.kt

**File Path:** `app/src/main/java/com/combustiblelemonlabs/farepay/ui/theme/Color.kt`  
**Size:** 11 lines

**Purpose/Responsibility:**
- Defines fallback static color values for light/dark themes

**Key Values:**
- `Purple80`, `PurpleGrey80`, `Pink80` (dark theme)
- `Purple40`, `PurpleGrey40`, `Pink40` (light theme)

**Notes:**
- Hardcoded hex values (contradicts dynamic color philosophy, but only used as fallback)
- Limited color palette (only primary, secondary, tertiary defined)

---

### 1.12 ui/theme/Type.kt

**File Path:** `app/src/main/java/com/combustiblelemonlabs/farepay/ui/theme/Type.kt`  
**Size:** 34 lines

**Purpose/Responsibility:**
- Defines custom typography for the app

**Key Values:**
- `Typography` — Material 3 Typography with customized `bodyLarge`

**Notes:**
- Only `bodyLarge` is customized; rest use Material 3 defaults

---

### 1.13 app/build.gradle.kts

**File Path:** `app/build.gradle.kts`  
**Size:** ~200 lines

**Purpose/Responsibility:**
- App-level build configuration and dependencies

**Key Dependencies:**
- Navigation 3: `androidx.navigation3.runtime`, `androidx.navigation3.ui`, `androidx.navigation3.compose`
- Adaptive: `androidx.compose.adaptive`, `androidx.compose.adaptive.layout`, `androidx.compose.adaptive.navigation3`
- Material 3: `androidx.compose.material3`, material icons core & extended
- Lifecycle: `androidx.lifecycle.runtime.compose`, `androidx.lifecycle.viewmodel.compose`, `androidx.lifecycle.viewmodel.navigation3`
- Activity Compose: `androidx.activity.compose`
- CameraX: camera2, core, lifecycle, view (unused in current code)
- Room: room-runtime, room-ktx, room-compiler (ksp) (unused)
- Retrofit, OkHttp, Moshi, logging interceptor (unused)
- Play Services Location (unused)
- Coil Compose (unused)
- Datastore Preferences (unused)

**Notes:**
- Heavy dependency set with many unused libraries (CameraX, Room, Retrofit, etc.)
- Uses Navigation 3 (correct)
- Uses `libs.versions.toml` for version management (not shown but referenced)

---

### 1.14 AndroidManifest.xml

**File Path:** `app/src/main/AndroidManifest.xml`  
**Size:** 30 lines

**Purpose/Responsibility:**
- Declares app permissions, components, and theme

**Key Declarations:**
- `INTERNET` permission
- `MainActivity` as launcher activity
- `@style/Theme.FarePay` theme
- `windowSoftInputMode="adjustResize"`
- `supportsRtl="true"`

**Notes:**
- Minimal manifest, appropriate for single-activity Compose app
- No foreground service, location permissions, or camera permissions declared (despite CameraX/location dependencies)

---

### 1.15 res/values/colors.xml

**File Path:** `app/src/main/res/values/colors.xml`  
**Size:** 10 lines

**Purpose/Responsibility:**
- Legacy color resource definitions

**Values:** purple_200, purple_500, purple_700, teal_200, teal_700, black, white

**Notes:**
- Not referenced by Compose theme (Theme.kt uses programmatic Color definitions)
- Legacy/View-system colors, effectively unused

---

### 1.16 res/values/themes.xml

**File Path:** `app/src/main/res/values/themes.xml`  
**Size:** 5 lines

**Purpose/Responsibility:**
- Legacy theme definition

**Value:** `Theme.FarePay` extends `android:Theme.Material.Light.NoActionBar`

**Notes:**
- Minimal; Compose theme overrides at runtime

---

### 1.17 res/values/strings.xml

**File Path:** `app/src/main/res/values/strings.xml`  
**Size:** 65 lines

**Purpose/Responsibility:**
- All string resources for the app

**Notes:**
- Well-organized with comments grouping related strings
- All UI strings externalized (good practice)

---

### 1.18 res/drawable/ic_launcher_background.xml & ic_launcher_foreground.xml

**File Path:** `app/src/main/res/drawable/ic_launcher_background.xml` (171 lines), `ic_launcher_foreground.xml` (30 lines)

**Purpose/Responsibility:**
- Adaptive icon background (green grid pattern) and foreground (vehicle/car graphic)

**Notes:**
- Adaptive icon properly configured with background + foreground + monochrome layers
- Icon design is vehicle/transportation themed (appropriate for ride app)

---

---

## 2. Architectural Assessment

### 2.1 Overall Architecture Pattern

**Pattern:** Simplified MVVM (Model-View-ViewModel) with Unidirectional Data Flow

| Layer | Implementation |
|-------|---------------|
| **View** | Jetpack Compose screens (stateless composables) |
| **ViewModel** | `androidx.lifecycle.ViewModel` with `StateFlow` |
| **Model** | Data classes (state objects), no repository/data layer |
| **Navigation** | Jetpack Navigation 3 with type-safe `@Serializable` routes |

**Assessment:** The app follows a clean MVVM pattern at the presentation layer. Views observe `StateFlow` from ViewModels and emit events via callbacks. However, there is **no repository or data layer** — all "business logic" is simulated with `delay()` calls directly in ViewModels. This is acceptable for a prototype/MVP but not production-ready.

### 2.2 Navigation Structure and Flow

**Navigation Graph:** Single-activity, Navigation 3 `NavHost` in `MainActivity`

**Flow:**
```
RoleSelectionRoute
    ├─ Rider → RideRequestRoute
    ├─ Driver → FareNegotiationRoute
RideRequestRoute → FareNegotiationRoute (onRideRequested)
FareNegotiationRoute → RideStatusRoute (onMatched, when NegotiationStatus == Matched)
RideStatusRoute → (terminal, no forward navigation)
```

**Route Types:**
- `RoleSelectionRoute` — object (no args)
- `RideRequestRoute` — object (no args)
- `FareNegotiationRoute` — data class (pickup, dropoff, proposedFare)
- `RideStatusRoute` — data class (pickup, dropoff, agreedFare, driverName, driverRating, vehicleInfo)

**Assessment:**
- ✅ Uses Navigation 3 (correct per requirements)
- ✅ Type-safe routes with `@Serializable` (no string-based routes)
- ✅ Data classes carry typed arguments between screens
- ⚠️ Navigation logic is centralized in `MainActivity` (FarePayNavHost) — acceptable for small app but doesn't scale
- ⚠️ No deep link support configured
- ⚠️ No conditional navigation (e.g., authenticated vs. anonymous)

### 2.3 State Management Approach

**Pattern:** `StateFlow` + `collectAsState()` in Compose

| ViewModel | State Type | State Flow Pattern |
|-----------|-----------|-------------------|
| `RideRequestViewModel` | `RideRequestState` | `MutableStateFlow` → `StateFlow` |
| `FareNegotiationViewModel` | `NegotiationState` | `MutableStateFlow` → `StateFlow` |
| `RideStatusViewModel` | `RideStatusState` | `MutableStateFlow` → `StateFlow` |

**Assessment:**
- ✅ Each ViewModel exposes `StateFlow` collected via `collectAsState()` — idiomatic Compose
- ✅ State is immutable (data classes with `copy()`)
- ✅ ViewModels scoped to NavBackStack via `viewModel()` (Navigation 3 integration)
- ⚠️ `counterOfferText` in `FareNegotiationScreen` is local Compose state duplicated from ViewModel — creates two sources of truth
- ⚠️ No `SavedStateHandle` integration for process death recovery
- ⚠️ No error handling beyond simple string messages

### 2.4 Separation of Concerns

| Concern | Location | Status |
|---------|----------|--------|
| UI / Presentation | `screens/` | ✅ Well-separated |
| UI State | `viewmodel/` (data classes) | ✅ Clean |
| Business Logic | `viewmodel/` (ViewModel methods) | ⚠️ Logic mixed with UI state management |
| Data / Repository | None | ❌ Missing entirely |
| Navigation | `MainActivity.kt` | ⚠️ Centralized but coupled to Activity |
| Theming | `ui/theme/` | ✅ Well-organized |
| Strings | `res/values/strings.xml` | ✅ Externalized |

**Assessment:** Good separation between UI and state management. However, the **absence of a repository/data layer** means business logic (ride matching, fare negotiation simulation) lives directly in ViewModels. This violates clean architecture principles and makes testing and maintenance harder.

### 2.5 Strengths of the Current Design

1. **Navigation 3 implementation:** Correctly uses type-safe `@Serializable` routes, `NavHost`, and `viewModel()` scoping — aligns with project requirements.

2. **MVVM with StateFlow:** Clean unidirectional data flow from ViewModel → View, with events flowing back via callbacks.

3. **Compose UI:** 100% Jetpack Compose, no XML layouts, Material 3 components throughout.

4. **Edge-to-Edge:** `enableEdgeToEdge()` called in `MainActivity`, `Scaffold` handles insets.

5. **Dynamic Color:** `dynamicLightColorScheme`/`dynamicDarkColorScheme` with fallback for Android 12+.

6. **Preview coverage:** Every screen has `@Preview` composables.

7. **String externalization:** All UI strings in `strings.xml` with good organization.

8. **Adaptive icon:** Properly configured adaptive icon with background, foreground, and monochrome layers.

9. **Status state machine:** `RideStatusViewModel` has clean guard clauses preventing invalid status transitions.

### 2.6 Potential Improvements and Architectural Concerns

#### Critical Issues:

1. **No Repository/Data Layer (Major)**
   - All "network" operations are simulated with `delay(1000L)` in ViewModels
   - No Retrofit/Room usage despite dependencies being declared
   - Cannot easily swap mock for real API
   - **Recommendation:** Add repository interface, implement with Retrofit, inject via Hilt/Koin

2. **Business Logic in ViewModels (Major)**
   - Ride matching simulation, negotiation state transitions live in ViewModels
   - Hard to unit test independently of Android lifecycle
   - **Recommendation:** Extract to Use Cases / Domain layer

3. **Duplicate Counter-Offer State (Moderate)**
   - `counterOfferText` exists in both Compose `remember` and `NegotiationState.counterOffer`
   - **Recommendation:** Move counter-offer text entirely into ViewModel state

4. **Unused Dependencies (Moderate)**
   - CameraX, Room, Retrofit, Moshi, Play Services Location, Coil, Datastore all declared but unused
   - Increases APK size and build time
   - **Recommendation:** Remove unused dependencies

5. **No Dependency Injection (Moderate)**
   - ViewModels instantiated directly via `viewModel()` without Hilt/Koin
   - **Recommendation:** Add Hilt for ViewModel injection

6. **No SavedStateHandle (Moderate)**
   - State lost on process death/configuration change
   - **Recommendation:** Add `SavedStateHandle` to ViewModels

#### Moderate Issues:

7. **Hardcoded Driver Data (Moderate)**
   - `RideStatusRoute` in NavHost hardcodes `driverName = "Driver Alex"`, `driverRating = 4.8f`, `vehicleInfo = "Toyota Camry · ABC-1234"`
   - **Recommendation:** These should come from a real ride-matching service

8. **Theme Uses Hardcoded Hex Fallback Colors (Minor)**
   - Color.kt defines `Purple40 = Color(0xFF6650a4)` etc.
   - Contradicts dynamic color philosophy (but only used as fallback)
   - **Recommendation:** Acceptable for fallback, but could use Material Theme Builder generated colors

9. **TopAppBar Color (Minor)**
   - `containerColor = MaterialTheme.colorScheme.surface` — not using primary color
   - **Recommendation:** Use `primary` container color for better Material 3 compliance

10. **No Error Handling Beyond Strings (Minor)**
    - Errors shown as simple Text with `colorScheme.error`
    - No Snackbar, no retry logic beyond "Try Again" button
    - **Recommendation:** Add SnackbarHost for system-level error display

### 2.7 Alignment with Project Requirements

**Requirement: Ride Negotiation App**

| Requirement | Alignment | Notes |
|-------------|-----------|-------|
| Role selection (Rider/Driver) | ✅ Fully implemented | RoleSelectionScreen |
| Ride request with proposed fare | ✅ Fully implemented | RideRequestScreen |
| Fare negotiation (accept/counter-offer) | ✅ Fully implemented | FareNegotiationScreen |
| Ride status tracking | ✅ Fully implemented | RideStatusScreen |
| Material Design 3 | ✅ Implemented | MaterialTheme, M3 components |
| Dynamic color | ✅ Implemented | dynamicLight/darkColorScheme |
| Edge-to-Edge | ✅ Implemented | enableEdgeToEdge() |
| Navigation 3 | ✅ Implemented | NavHost, @Serializable routes |
| ViewModel scoping | ✅ Implemented | viewModel() from navigation3 |
| Previews | ✅ Implemented | All screens have @Preview |
| Adaptive icon | ✅ Implemented | Background + foreground + monochrome |

**Overall Alignment:** The app aligns well with the functional requirements for a ride negotiation MVP. All core user flows are implemented: role selection → ride request → fare negotiation → ride status tracking. The technical stack (Navigation 3, Compose M3, ViewModel/StateFlow) matches the project requirements.

**Gap to Production:** The app is a **functional prototype** but lacks a data layer, real API integration, dependency injection, error resilience, and process death recovery needed for production.

---

## 3. Summary Recommendations

### Immediate (MVP → Production Ready):
1. Add repository layer with Retrofit for API communication
2. Extract business logic from ViewModels into Use Cases
3. Remove unused dependencies (CameraX, Room, Retrofit if unused, etc.)
4. Add Hilt for dependency injection
5. Add `SavedStateHandle` to ViewModels
6. Move `counterOfferText` entirely into ViewModel state
7. Add SnackbarHost for error display

### Short Term:
8. Add deep link support
9. Add unit tests for ViewModels
10. Add instrumented tests for navigation flow
11. Implement real driver matching data instead of hardcoded values

### Long Term:
12. Add clean architecture layers (domain, data, presentation)
13. Add offline support with Room/local database
14. Add push notifications for ride status updates
15. Add real-time location tracking (requires location permissions)

---

## File Index

| File | Path | Role |
|------|------|------|
| MainActivity.kt | `app/src/main/java/com/combustiblelemonlabs/farepay/MainActivity.kt` | App shell, Navigation 3 host |
| AppRoutes.kt | `app/src/main/java/com/combustiblelemonlabs/farepay/navigation/AppRoutes.kt` | Type-safe route definitions |
| RoleSelectionScreen.kt | `app/src/main/java/com/combustiblelemonlabs/farepay/screens/RoleSelectionScreen.kt` | Rider/Driver role selection |
| RideRequestScreen.kt | `app/src/main/java/com/combustiblelemonlabs/farepay/screens/RideRequestScreen.kt` | Ride request form |
| FareNegotiationScreen.kt | `app/src/main/java/com/combustiblelemonlabs/farepay/screens/FareNegotiationScreen.kt` | Fare negotiation UI |
| RideStatusScreen.kt | `app/src/main/java/com/combustiblelemonlabs/farepay/screens/RideStatusScreen.kt` | Ride status tracking |
| RideRequestViewModel.kt | `app/src/main/java/com/combustiblelemonlabs/farepay/viewmodel/RideRequestViewModel.kt` | Ride request state |
| FareNegotiationViewModel.kt | `app/src/main/java/com/combustiblelemonlabs/farepay/viewmodel/FareNegotiationViewModel.kt` | Negotiation state machine |
| RideStatusViewModel.kt | `app/src/main/java/com/combustiblelemonlabs/farepay/viewmodel/RideStatusViewModel.kt` | Ride status state machine |
| Theme.kt | `app/src/main/java/com/combustiblelemonlabs/farepay/ui/theme/Theme.kt` | Compose Material 3 theme |
| Color.kt | `app/src/main/java/com/combustiblelemonlabs/farepay/ui/theme/Color.kt` | Fallback color definitions |
| Type.kt | `app/src/main/java/com/combustiblelemonlabs/farepay/ui/theme/Type.kt` | Typography definitions |
| app/build.gradle.kts | `app/build.gradle.kts` | Dependencies and build config |
| AndroidManifest.xml | `app/src/main/AndroidManifest.xml` | App manifest |
| strings.xml | `app/src/main/res/values/strings.xml` | All string resources |
| ic_launcher_background.xml | `app/src/main/res/drawable/ic_launcher_background.xml` | Adaptive icon background |
| ic_launcher_foreground.xml | `app/src/main/res/drawable/ic_launcher_foreground.xml` | Adaptive icon foreground |
