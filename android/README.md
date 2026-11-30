# Android app foundation

Native Android application using Kotlin, Jetpack Compose and Gradle.

Suggested packages:
- `core/` — networking, storage, common UI and utilities
- `feature/` — feature-oriented screens and state
- `data/` — repositories and DTO mappings
- `domain/` — use cases and domain models (keep this lightweight)

This task establishes the Kotlin/Compose/Material 3 foundation, centralized navigation,
manual configuration and placeholder Home/About destinations. Business features are
intentionally deferred to later Android tasks.

Build and test from this directory:

```text
gradlew.bat assembleDebug
gradlew.bat test
```

The debug API base URL is `http://10.0.2.2:8000/api/v1/` for an Android emulator.
It is generated through `BuildConfig` and can be changed in the debug build type;
no feature screen contains a backend URL. Release uses a non-production placeholder
until a release environment is explicitly configured.

Use MVVM/UDF, coroutines and Flow in later feature tasks. Use Retrofit/OkHttp for API access,
DataStore for preferences, and secure platform storage for auth tokens.
Do not commit `local.properties`, signing keys or secrets.
