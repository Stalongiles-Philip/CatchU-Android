# CatchU Android

CatchU is a social meetup app. Users sign in by phone OTP, Google or Facebook, sync friends from contacts, Google and Facebook, see which friends live in their city, and plan meetings with them.

The 40-day build plan is in [plan.md](plan.md). Days 1–20 build this app; Days 21–40 build the Spring Boot backend in `CatchU-Backend`.

## Requirements

- Android Studio (latest stable) or the command line with JDK 21
- Android SDK platform 37 (compileSdk and targetSdk 37, minSdk 26)

## Build variants

| Flavor (`backend`) | What it talks to |
|---|---|
| `mock` | In-memory fake backend (`FakeCatchUApi`, from Day 3). Default for Days 1–38. |
| `prod` | The real CatchU backend over Retrofit (wired on Day 39). |

Build types are `debug` and `release`, so the variants are `mockDebug`, `mockRelease`, `prodDebug` and `prodRelease`. The mock and debug builds get application id suffixes (`com.catchu.app.mock.debug`), so they can be installed alongside each other.

## Common commands

```bash
./gradlew installMockDebug          # build and install on a device or emulator
./gradlew testMockDebugUnitTest     # unit tests
./gradlew ktlintCheck detekt        # style and static analysis
./gradlew ktlintFormat              # auto-fix style issues
./gradlew lintMockDebug             # Android Lint
```

Run `./gradlew ktlintCheck detekt lintMockDebug testMockDebugUnitTest` before opening a PR. CI (`.github/workflows/ci.yml`) runs the same checks and builds both flavors.

## Workflow

Each plan day is one branch and one pull request:

1. Branch `feat/dNN-<slug>` off `main`.
2. Implement that day's scope, with tests.
3. Open a PR titled `[DNN] <title>` using the template.
4. Merge once CI is green, then start the next day.

## Architecture

Single `:app` module, packaged by feature (`com.catchu.app`):

```
core/designsystem   CatchUTheme (light/dark colour schemes, typography), shared components
core/network        CatchUApi (Retrofit), NetworkResult, API models
core/common/ui      UiState<T> (Loading / Success / Error) and UiText
feature/<name>      one package per feature: screens, ViewModels, Hilt modules
navigation          type-safe routes, CatchUNavHost, CatchUApp (scaffold + bottom bar)
```

- **DI:** Hilt. `CatchUApplication` is the `@HiltAndroidApp`; ViewModels are `@HiltViewModel` and are obtained in Compose with `hiltViewModel()`.
- **State:** ViewModels expose a `StateFlow` of state and take user actions as plain function calls. Screens come in pairs: a stateful `XxxScreen` that owns the ViewModel or state, and a stateless `XxxContent` that only renders its parameters (used by previews and tests).
- **Navigation:** `@Serializable` route objects in `navigation/Routes.kt`. Screens never see the `NavController`; they expose callbacks, and `CatchUNavHost` decides where each leads and which back stack entries to clear.

```
Splash ─▶ Auth graph (Phone ─▶ OTP, Phone ─▶ Social sign-in)
       ─▶ Onboarding graph (Profile setup)
       ─▶ Main graph (bottom bar: Friends · Meetings · Profile)
```

Signing in clears the Auth screens, finishing onboarding clears Onboarding, and signing out clears everything, so Back never returns to a finished flow.

## API

[docs/api/openapi.yaml](docs/api/openapi.yaml) is the contract with the backend and the source of truth. To change the API, edit the spec first, then `CatchUApi` and `core/network/model`. `OpenApiContractTest` fails until they match.

- **Results:** every `CatchUApi` function returns a `NetworkResult`: `Success`, `HttpError` (with the RFC 7807 problem), `NetworkError` (offline, timeout) or `UnexpectedError` (unreadable answer). Nothing is thrown.
- **`prod`:** Retrofit, calling `BASE_URL` (`http://10.0.2.2:8080/`, the development machine as seen from the emulator, until Day 39).
- **`mock`:** `FakeCatchUApi`, in memory, with a 400 ms delay. It enforces the contract's rules, and its state resets when the app restarts.

| To try in `mock` | Use |
|---|---|
| Existing, onboarded account | `+919876543210`, Google or Facebook |
| New account that needs onboarding | any other valid number, such as `+14155550123` |
| OTP | `123456` (anything else is rejected) |

The screens start using the API on Day 5.

## Code style

- Kotlin style comes from ktlint (`android_studio` code style), configured in `.editorconfig`.
- Detekt runs with the default rules plus the overrides in `config/detekt/detekt.yml`, which allow PascalCase `@Composable` functions.
