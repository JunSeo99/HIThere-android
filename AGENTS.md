# Repository Guidelines

## Project Structure & Module Organization
- `app/` is the main Android application module.
- `app/src/main/java/com/dku/junseo/hithere/` contains Kotlin source.
  - `data/`, `domain/`, and `presentation/` follow a layered structure.
  - `di/` holds Hilt dependency injection setup.
  - `ui/` and `ui/theme/` contain Jetpack Compose UI and theming.
- `app/src/main/res/` contains Android resources (layouts, drawables, values).
- `app/src/test/` holds JVM unit tests; `app/src/androidTest/` holds instrumented tests.

## Build, Test, and Development Commands
Use the Gradle wrapper from the repo root.
- `./gradlew assembleDebug` builds a debug APK.
- `./gradlew installDebug` installs the debug build on a connected device/emulator.
- `./gradlew test` runs JVM unit tests.
- `./gradlew connectedAndroidTest` runs instrumented tests on a device/emulator.
- `./gradlew lint` runs Android lint checks.

## Coding Style & Naming Conventions
- Kotlin, Android Studio default formatting, 4-space indentation.
- Packages follow the existing namespace: `com.dku.junseo.hithere`.
- Classes and composables use `PascalCase`; functions and variables use `camelCase`.
- Keep feature code within its layer (e.g., repository in `data/`, use case in `domain/usecase/`).

## Testing Guidelines
- Unit tests use JUnit (`app/src/test/`), instrumentation uses AndroidX test + Espresso (`app/src/androidTest/`).
- Name test classes with `*Test` and keep tests close to the feature layer they validate.
- Prefer fast JVM tests for business logic; reserve UI tests for critical flows.

## Commit & Pull Request Guidelines
- Existing history uses a conventional-style prefix (e.g., `feat:`). Follow `type: short description`.
- Keep commits focused on a single change.
- PRs should include a clear description, linked issue (if any), and screenshots for UI changes.

## Configuration & Local Setup
- `local.properties` is required for the Android SDK path and should stay local.
- `app/google-services.json` is present for Firebase; avoid committing changes unless required.
