# FarePay

A ride-negotiation Android app built with Kotlin and Jetpack Compose (Material 3) and Navigation 3. A Rider picks a role, requests a ride with a proposed fare, the driver accepts or counter-offers, and the ride progresses through its status lifecycle.

> Status: functional prototype / MVP. Ride matching and negotiation are simulated in-process (no backend or data layer yet). See [ARCHITECTURAL_REVIEW.md](ARCHITECTURAL_REVIEW.md) for the full architecture analysis and recommendations.

## Tech stack

- Kotlin, Jetpack Compose (Material 3), Navigation 3 (type-safe `@Serializable` routes)
- Hilt for dependency injection
- minSdk 26, compile/target SDK 37

## Project layout

```
app/src/main/java/com/combustiblelemonlabs/farepay/
  MainActivity.kt              # app shell + Navigation 3 host
  navigation/AppRoutes.kt      # type-safe routes
  screens/                     # RoleSelection, RideRequest, FareNegotiation, RideStatus
  viewmodel/                   # request / negotiation / status state machines
  ui/theme/                    # Compose theme (Theme, Color, Type)
```

## License

This software is proprietary and all rights are reserved by the copyright holder. No license or other permission is granted. See [NOTICE](NOTICE) for the full notice.
