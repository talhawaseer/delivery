# Android Agent Instructions

Applies to future `android/` work.

## Phase boundary
Android is Phase 2 and is not part of Phase 1 acceptance. Do not create Android implementation tasks unless the project owner approves Phase 2 scope.

## Approved technical direction
- Kotlin
- Android Studio
- Gradle build system (Kotlin DSL preferred)
- Jetpack Compose
- Shared Django REST API

## When Phase 2 is authorized
- Follow MVVM/UDF or another documented, consistent state architecture.
- Use typed API models aligned with OpenAPI.
- Store authentication credentials using secure Android storage; never plaintext preferences.
- Handle offline/network/error/loading states.
- Do not embed API secrets.
- Enforce business rules on backend; Android is an untrusted client.
- Add unit, UI and API integration tests.
- Document permissions, signing, build variants and release process.
