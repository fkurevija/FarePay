# FarePay

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Platform" />
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/License-Proprietary-red.svg?style=for-the-badge" alt="License" />
  <a href="https://github.com/fkurevija/FarePay/actions/workflows/ci.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/fkurevija/FarePay/ci.yml?branch=master&style=for-the-badge" alt="CI" />
  </a>
</p>

A ride-negotiation Android app built with Kotlin and Jetpack Compose (Material 3) and Navigation 2 (`NavHost`). A Rider picks a role, requests a ride with a proposed fare, the driver accepts or counter-offers, and the ride progresses through its status lifecycle.

> Status: functional prototype / MVP. Ride matching and negotiation are simulated in-process with in-memory repositories (no backend). See [ARCHITECTURAL_REVIEW.md](ARCHITECTURAL_REVIEW.md) for the full architecture analysis and recommendations.

## Tech stack

- Kotlin, Jetpack Compose (Material 3), Navigation 2 (`NavHost`) with type-safe `@Serializable` routes
- Hilt for dependency injection
- minSdk 26, compile/target SDK 37

## Project layout

```
app/src/main/java/com/combustiblelemonlabs/farepay/
  MainActivity.kt              # app shell + Navigation host
  navigation/AppRoutes.kt      # type-safe routes
  data/repository/             # in-memory ride / negotiation / history implementations
  di/FarePayModule.kt          # Hilt bindings
  domain/model/                # RideRequest, RideStatus, NegotiationState, RideHistory
  domain/repository/           # repository interfaces
  domain/usecase/              # create / match / accept / counter-offer / status use cases
  screens/                     # RoleSelection, RideRequest, FareNegotiation, RideStatus,
                               # DriverDashboard, RideHistory + Adaptive* tablet variants
  viewmodel/                   # request / negotiation / status / dashboard / history state machines
  ui/theme/                    # Compose theme (Theme, Color, Type)
  ui/components/               # shared components (e.g. status banner)
  ui/utils/                    # window-size helpers
```

## 🤖 AI Disclosure

Portions of this codebase, documentation, or tests were generated or refactored with the assistance of AI tools (e.g. GitHub Copilot, Claude, ChatGPT). All AI-generated outputs have been reviewed, tested, and verified by human maintainers.

## License

This software is proprietary and all rights are reserved by the copyright holder. No license or other permission is granted. See [NOTICE](NOTICE) for the full notice.
